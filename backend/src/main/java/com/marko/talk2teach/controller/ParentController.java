package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.meeting.MeetingResponse;
import com.marko.talk2teach.dto.parent.ParentProfileResponse;
import com.marko.talk2teach.dto.parent.ParentUpdateRequest;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.ParentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The parent's own cabinet (docs/05 section 3.2). The parent always comes from the token. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/parents/me")
@PreAuthorize("hasRole('PARENT')")
public class ParentController {

    private final ParentService parentService;

    @GetMapping
    public ParentProfileResponse getMyProfile(@AuthenticationPrincipal CurrentUser me) {
        return parentService.getMyProfile(me.id());
    }

    @PatchMapping
    public ParentProfileResponse updateMyProfile(@AuthenticationPrincipal CurrentUser me,
                                                 @Valid @RequestBody ParentUpdateRequest request) {
        return parentService.updateParent(me.id(), request);
    }

    @GetMapping("/meetings")
    public List<MeetingResponse> getMyMeetings(@AuthenticationPrincipal CurrentUser me) {
        return parentService.getMyMeetings(me.id());
    }
}
