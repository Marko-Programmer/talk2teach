package com.marko.talk2teach.service;

import com.marko.talk2teach.dto.meeting.MeetingRequest;
import com.marko.talk2teach.dto.meeting.MeetingResponse;
import com.marko.talk2teach.exception.ApiException;
import com.marko.talk2teach.exception.ErrorCode;
import com.marko.talk2teach.mapper.ChildMapper;
import com.marko.talk2teach.mapper.MeetingMapper;
import com.marko.talk2teach.model.*;
import com.marko.talk2teach.repository.ChildRepository;
import com.marko.talk2teach.repository.MeetingRepository;
import com.marko.talk2teach.repository.ParentRepository;
import com.marko.talk2teach.repository.TimeSlotRepository;
import com.marko.talk2teach.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingMapper meetingMapper;

    private final ParentRepository parentRepository;
    private final ChildRepository childRepository;
    private final TimeSlotRepository timeSlotRepository;

    private final Clock clock;

    // CREATE

    @Transactional
    public MeetingResponse createMeeting(Long userId, MeetingRequest request) {
        ParentProfile parentProfile = parentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Parent with user ID " + userId + " not found"));

        // Ownership: only own children can be booked for
        Child child = childRepository.findById(request.childId())
                .filter(c -> c.getParent().getId().equals(parentProfile.getId()))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Child not found"));

        TimeSlot timeSlot = timeSlotRepository.findById(request.timeSlotId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "TimeSlot not found"));

        if (timeSlot.getStatus() != SlotStatus.AVAILABLE) {
            throw new ApiException(ErrorCode.SLOT_NOT_AVAILABLE, "Time slot " + timeSlot.getId() + " is no longer available");
        }

        timeSlot.setStatus(SlotStatus.BOOKED);

        Meeting meeting = meetingMapper.toMeeting(request, timeSlot, parentProfile, child);
        meeting.setCreatedAt(LocalDateTime.now(clock));

        return meetingMapper.toMeetingResponse(meetingRepository.save(meeting));
    }

    // READ

    @Transactional(readOnly = true)
    public List<MeetingResponse> searchMeetings(LocalDate date) {
        List<Meeting> meetings;

        if (date != null) {
            LocalDateTime startOfDay = date.atStartOfDay();
            LocalDateTime endOfDay = date.atTime(LocalTime.MAX);
            meetings = meetingRepository.findBySlot_StartAtBetween(startOfDay, endOfDay);
        } else {
            meetings = meetingRepository.findAll();
        }

        return meetings.stream()
                .map(meetingMapper::toMeetingResponse)
                .toList();
    }

    // UPDATE

    @Transactional
    public void cancelMeeting(CurrentUser me, Long meetingId) {
        // Load + ownership: someone else's meeting looks the same as a missing one
        Meeting meeting = meetingRepository.findById(meetingId)
                .filter(m -> mayCancel(me, m))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Meeting with ID " + meetingId + " not found"));

        if (meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw new ApiException(ErrorCode.MEETING_NOT_CANCELLABLE, "Meeting " + meetingId + " is already cancelled");
        }

        meeting.setStatus(MeetingStatus.CANCELLED);
        meeting.getSlot().setStatus(SlotStatus.AVAILABLE);
    }

    /** Parent: own meeting; teacher: meeting in own slot; admin: any (docs/08 section 3). */
    private static boolean mayCancel(CurrentUser me, Meeting meeting) {
        return switch (me.role()) {
            case ADMIN -> true;
            case PARENT -> meeting.getParent() != null && meeting.getParent().getUser().getId().equals(me.id());
            case TEACHER -> meeting.getSlot().getTeacher().getUser().getId().equals(me.id());
        };
    }
}
