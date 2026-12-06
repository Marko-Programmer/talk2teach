package com.marko.talk2teach.controller;

import com.marko.talk2teach.model.Child;
import com.marko.talk2teach.model.Meeting;
import com.marko.talk2teach.model.MeetingStatus;
import com.marko.talk2teach.model.ParentProfile;
import com.marko.talk2teach.model.SlotStatus;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.TimeSlot;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.MeetingRepository;
import com.marko.talk2teach.repository.ParentRepository;
import com.marko.talk2teach.repository.TeacherRepository;
import com.marko.talk2teach.repository.TimeSlotRepository;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * "me" endpoints act on the user from the token; someone else's data looks like missing data (404).
 * GAP-03, GAP-04 in docs/06; docs/08 section 3.
 */
@Transactional
class MeEndpointsTest extends IntegrationTest {

    private static final LocalDateTime TOMORROW_10 = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private MeetingRepository meetingRepository;

    @Test
    @DisplayName("GET /parents/me returns the profile of the parent in the token")
    void parentsMe_returnsOwnProfile() throws Exception {
        ParentProfile parent = parent();

        mockMvc.perform(get("/parents/me").header(HttpHeaders.AUTHORIZATION, bearer(parent.getUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(parent.getUser().getEmail()));
    }

    @Test
    @DisplayName("TC-SEC-04: teacher directory contains no e-mail and no phone")
    void teacherDirectory_hasNoEmailOrPhone() throws Exception {
        TeacherProfile teacher = teacher();
        teacher.getUser().setPhone("+380671234567");
        ParentProfile parent = parent();

        mockMvc.perform(get("/teachers/" + teacher.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(parent.getUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherId").value(teacher.getId()))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist());
    }

    @Test
    @DisplayName("Teacher cannot delete another teacher's slot: 404, slot stays")
    void deleteSlot_ofOtherTeacher_returns404() throws Exception {
        TimeSlot otherSlot = slot(teacher());
        TeacherProfile me = teacher();

        mockMvc.perform(delete("/teachers/me/slots/" + otherSlot.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(me.getUser())))
                .andExpect(status().isNotFound());

        assertThat(timeSlotRepository.findById(otherSlot.getId())).isPresent();
    }

    @Test
    @DisplayName("Teacher deletes own free slot: 204")
    void deleteSlot_own_returns204() throws Exception {
        TeacherProfile me = teacher();
        TimeSlot slot = slot(me);

        mockMvc.perform(delete("/teachers/me/slots/" + slot.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(me.getUser())))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Parent cannot book for someone else's child: 404")
    void bookMeeting_forOtherParentsChild_returns404() throws Exception {
        TimeSlot slot = slot(teacher());
        ParentProfile other = parent();
        ParentProfile me = parent();

        mockMvc.perform(post("/meetings").header(HttpHeaders.AUTHORIZATION, bearer(me.getUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timeSlotId": %d, "childId": %d}
                                """.formatted(slot.getId(), other.getChildren().getFirst().getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Cancel: another parent and another teacher get 404")
    void cancelMeeting_byStranger_returns404() throws Exception {
        Meeting meeting = meeting();

        mockMvc.perform(post("/meetings/" + meeting.getId() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(parent().getUser())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/meetings/" + meeting.getId() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacher().getUser())))
                .andExpect(status().isNotFound());

        assertThat(meeting.getStatus()).isEqualTo(MeetingStatus.PLANNED);
    }

    @Test
    @DisplayName("Cancel: own parent, the slot's teacher and an admin may cancel")
    void cancelMeeting_byParentTeacherOrAdmin_returns204() throws Exception {
        Meeting byParent = meeting();
        mockMvc.perform(post("/meetings/" + byParent.getId() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(byParent.getParent().getUser())))
                .andExpect(status().isNoContent());

        Meeting byTeacher = meeting();
        mockMvc.perform(post("/meetings/" + byTeacher.getId() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(byTeacher.getSlot().getTeacher().getUser())))
                .andExpect(status().isNoContent());

        Meeting byAdmin = meeting();
        mockMvc.perform(post("/meetings/" + byAdmin.getId() + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(save(TestUsers.admin()))))
                .andExpect(status().isNoContent());
    }

    // ===== test data =====

    private ParentProfile parent() {
        User user = save(TestUsers.parent());
        ParentProfile profile = new ParentProfile();
        profile.setUser(user);
        Child child = new Child();
        child.setParent(profile);
        child.setFullName("Іван Коваль");
        child.setClassGroup("7-А");
        profile.getChildren().add(child);
        return parentRepository.saveAndFlush(profile);
    }

    private TeacherProfile teacher() {
        User user = save(TestUsers.teacher());
        TeacherProfile profile = new TeacherProfile();
        profile.setUser(user);
        profile.setSubjects(List.of("Математика"));
        profile.setClassrooms(List.of("214"));
        return teacherRepository.saveAndFlush(profile);
    }

    private TimeSlot slot(TeacherProfile teacher) {
        TimeSlot slot = new TimeSlot();
        slot.setTeacher(teacher);
        slot.setStartAt(TOMORROW_10);
        slot.setEndAt(TOMORROW_10.plusMinutes(15));
        slot.setClassroom("214");
        slot.setCreatedAt(LocalDateTime.now());
        return timeSlotRepository.saveAndFlush(slot);
    }

    private Meeting meeting() {
        ParentProfile parent = parent();
        Child child = parent.getChildren().getFirst();
        TimeSlot slot = slot(teacher());
        slot.setStatus(SlotStatus.BOOKED);

        Meeting meeting = new Meeting();
        meeting.setSlot(slot);
        meeting.setParent(parent);
        meeting.setChild(child);
        meeting.setChildNameSnapshot(child.getFullName());
        meeting.setClassGroupSnapshot(child.getClassGroup());
        meeting.setCreatedAt(LocalDateTime.now());
        return meetingRepository.saveAndFlush(meeting);
    }
}
