package com.marko.talk2teach.repository;

import com.marko.talk2teach.model.Child;
import com.marko.talk2teach.model.Meeting;
import com.marko.talk2teach.model.MeetingStatus;
import com.marko.talk2teach.model.ParentProfile;
import com.marko.talk2teach.model.SlotStatus;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.TimeSlot;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The two safety nets against double booking work on a real PostgreSQL (BR-21, ADR-0007):
 * the slot's {@code @Version} and the partial unique index {@code ux_meetings_slot_planned}.
 * Each test runs in a transaction that is rolled back, so no data is left behind.
 */
@Transactional
class TimeSlotLockingTest extends IntegrationTest {

    private static final LocalDateTime TOMORROW_10 = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private MeetingRepository meetingRepository;

    @Test
    @DisplayName("New slot is AVAILABLE with version 0; every change increases the version")
    void save_newSlotIsAvailable_andVersionGrowsOnChange() {
        TimeSlot slot = slot();

        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
        assertThat(slot.getVersion()).isZero();

        slot.setStatus(SlotStatus.BOOKED);
        timeSlotRepository.saveAndFlush(slot);

        assertThat(slot.getVersion()).isEqualTo(1);
    }

    @Test
    @DisplayName("BR-21: saving a slot read before another change throws an optimistic lock error")
    void save_whenSlotWasChangedInBetween_throwsOptimisticLockingFailure() {
        Long slotId = slot().getId();
        entityManager.clear();

        // Request A reads the slot (version 0) ...
        TimeSlot staleCopy = timeSlotRepository.findById(slotId).orElseThrow();
        entityManager.detach(staleCopy);

        // ... request B books it first (version 0 -> 1) ...
        TimeSlot fresh = timeSlotRepository.findById(slotId).orElseThrow();
        fresh.setStatus(SlotStatus.BOOKED);
        timeSlotRepository.saveAndFlush(fresh);
        entityManager.detach(fresh);

        // ... then request A saves its old copy.
        staleCopy.setStatus(SlotStatus.BOOKED);

        assertThatThrownBy(() -> timeSlotRepository.saveAndFlush(staleCopy))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    @Test
    @DisplayName("BR-21: the database rejects a second PLANNED meeting for the same slot")
    void saveMeeting_whenSlotAlreadyHasPlannedMeeting_isRejectedByIndex() {
        TimeSlot slot = slot();
        meetingRepository.saveAndFlush(meeting(slot, MeetingStatus.PLANNED));

        assertThatThrownBy(() -> meetingRepository.saveAndFlush(meeting(slot, MeetingStatus.PLANNED)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_meetings_slot_planned");
    }

    @Test
    @DisplayName("TC-32: after a cancellation the same slot can get a new PLANNED meeting")
    void saveMeeting_whenOtherMeetingOfSlotIsCancelled_isAllowed() {
        TimeSlot slot = slot();
        meetingRepository.saveAndFlush(meeting(slot, MeetingStatus.CANCELLED));

        meetingRepository.saveAndFlush(meeting(slot, MeetingStatus.PLANNED));

        List<Meeting> meetings = meetingRepository.findAll().stream()
                .filter(m -> m.getSlot().getId().equals(slot.getId()))
                .toList();
        assertThat(meetings).extracting(Meeting::getStatus)
                .containsExactlyInAnyOrder(MeetingStatus.CANCELLED, MeetingStatus.PLANNED);
    }

    @Test
    @DisplayName("The database accepts only AVAILABLE, BOOKED and CLOSED as slot status")
    void updateSlot_withUnknownStatus_isRejectedByCheckConstraint() {
        Long slotId = slot().getId();

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE time_slots SET status = 'LOST' WHERE id = ?", slotId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_time_slots_status");
    }

    // ===== test data =====

    private TimeSlot slot() {
        User user = save(TestUsers.teacher());
        TeacherProfile teacher = new TeacherProfile();
        teacher.setUser(user);
        teacher.setClassrooms(List.of("214"));
        teacherRepository.saveAndFlush(teacher);

        TimeSlot slot = new TimeSlot();
        slot.setTeacher(teacher);
        slot.setStartAt(TOMORROW_10);
        slot.setEndAt(TOMORROW_10.plusMinutes(15));
        slot.setClassroom("214");
        slot.setCreatedAt(LocalDateTime.now());
        return timeSlotRepository.saveAndFlush(slot);
    }

    private Meeting meeting(TimeSlot slot, MeetingStatus status) {
        User user = save(TestUsers.parent());
        ParentProfile parent = new ParentProfile();
        parent.setUser(user);
        Child child = new Child();
        child.setParent(parent);
        child.setFullName("Іван Коваль");
        child.setClassGroup("7-А");
        parent.getChildren().add(child);
        parentRepository.saveAndFlush(parent);

        Meeting meeting = new Meeting();
        meeting.setSlot(slot);
        meeting.setParent(parent);
        meeting.setChild(child);
        meeting.setChildNameSnapshot(child.getFullName());
        meeting.setClassGroupSnapshot(child.getClassGroup());
        meeting.setStatus(status);
        meeting.setCreatedAt(LocalDateTime.now());
        return meeting;
    }
}
