package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.meeting.MeetingResponse;
import com.marko.talk2teach.dto.teacher.TeacherProfileResponse;
import com.marko.talk2teach.dto.teacher.TeacherSummaryResponse;
import com.marko.talk2teach.dto.teacher.TeacherUpdateRequest;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Teacher directory for parents and admins, and the teacher's own cabinet (docs/05 section 3.3).
 * Slots are in {@link TeacherSlotController}.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    // ===== Directory (no e-mail, no phone) =====

    @GetMapping
    @PreAuthorize("hasAnyRole('PARENT', 'ADMIN')")
    public List<TeacherSummaryResponse> searchTeachers(@RequestParam(required = false) List<String> subjects,
                                                       @RequestParam(required = false) String fullName) {
        return teacherService.searchTeachers(subjects, fullName);
    }

    @GetMapping("/{teacherId}")
    @PreAuthorize("hasAnyRole('PARENT', 'ADMIN')")
    public TeacherSummaryResponse getTeacherById(@PathVariable Long teacherId) {
        return teacherService.getTeacherById(teacherId);
    }

    // ===== Own cabinet =====

    @GetMapping("/me")
    @PreAuthorize("hasRole('TEACHER')")
    public TeacherProfileResponse getMyProfile(@AuthenticationPrincipal CurrentUser me) {
        return teacherService.getMyProfile(me.id());
    }

    @PatchMapping("/me")
    @PreAuthorize("hasRole('TEACHER')")
    public TeacherProfileResponse updateMyProfile(@AuthenticationPrincipal CurrentUser me,
                                                  @Valid @RequestBody TeacherUpdateRequest request) {
        return teacherService.updateTeacher(me.id(), request);
    }

    @GetMapping("/me/meetings")
    @PreAuthorize("hasRole('TEACHER')")
    public List<MeetingResponse> getMyMeetings(@AuthenticationPrincipal CurrentUser me,
                                               @RequestParam(required = false)
                                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return teacherService.getMyMeetings(me.id(), date);
    }
}
