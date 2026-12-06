package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.meeting.MeetingRequest;
import com.marko.talk2teach.dto.meeting.MeetingResponse;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.MeetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Booking and cancelling meetings (docs/05 section 3.5). The admin's list is GET /admin/meetings. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/meetings")
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    @PreAuthorize("hasRole('PARENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public MeetingResponse createMeeting(@AuthenticationPrincipal CurrentUser me,
                                         @Valid @RequestBody MeetingRequest request) {
        return meetingService.createMeeting(me.id(), request);
    }

    /** Parent: own meeting; teacher: meeting in own slot; admin: any. Otherwise 404. */
    @PostMapping("/{meetingId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelMeeting(@AuthenticationPrincipal CurrentUser me, @PathVariable Long meetingId) {
        meetingService.cancelMeeting(me, meetingId);
    }
}
