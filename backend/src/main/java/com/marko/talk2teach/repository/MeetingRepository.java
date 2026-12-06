package com.marko.talk2teach.repository;

import com.marko.talk2teach.model.Meeting;
import com.marko.talk2teach.model.MeetingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    // teachers

    List<Meeting> findBySlot_Teacher_UserId(Long userId);

    List<Meeting> findBySlot_Teacher_UserIdAndSlot_StartAtBetween(
            Long userId, LocalDateTime start, LocalDateTime end);


    // parents

    List<Meeting> findByParent_UserId(Long userId);


    // general / admins

    List<Meeting> findBySlot_StartAtBetween(LocalDateTime start, LocalDateTime end);


    // scheduler

    @Modifying
    @Query("UPDATE Meeting m SET m.status = :newStatus " +
           "WHERE m.status = :oldStatus AND m.slot.endAt < :now")
    void updateStatusForExpiredMeetings(MeetingStatus newStatus, MeetingStatus oldStatus, LocalDateTime now);
}