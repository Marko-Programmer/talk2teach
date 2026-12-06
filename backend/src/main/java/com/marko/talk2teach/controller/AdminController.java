package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.admin.AdminCreateRequest;
import com.marko.talk2teach.dto.admin.StaffCreatedResponse;
import com.marko.talk2teach.dto.admin.TeacherCreateRequest;
import com.marko.talk2teach.dto.meeting.MeetingResponse;
import com.marko.talk2teach.dto.teacher.TeacherProfileResponse;
import com.marko.talk2teach.dto.teacher.TeacherUpdateRequest;
import com.marko.talk2teach.dto.user.UserResponse;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.AdminService;
import com.marko.talk2teach.service.MeetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final MeetingService meetingService;

    @PostMapping("/teachers")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffCreatedResponse createTeacher(@Valid @RequestBody TeacherCreateRequest request) {
        return adminService.createTeacher(request);
    }

    @PostMapping("/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffCreatedResponse createAdmin(@Valid @RequestBody AdminCreateRequest request) {
        return adminService.createAdmin(request);
    }

    @PatchMapping("/teachers/{userId}")
    public TeacherProfileResponse updateTeacher(@PathVariable Long userId,
                                                @Valid @RequestBody TeacherUpdateRequest request) {
        return adminService.updateTeacher(userId, request);
    }

    @PostMapping("/users/{userId}/reset-password")
    public StaffCreatedResponse resetPassword(@AuthenticationPrincipal CurrentUser me, @PathVariable Long userId) {
        return adminService.resetPassword(me.id(), userId);
    }

    /** All meetings, optionally of one day (FR-ADM-07). Replaces the old GET /meetings/search. */
    @GetMapping("/meetings")
    public List<MeetingResponse> getMeetings(@RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return meetingService.searchMeetings(date);
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers(@RequestParam(required = false) Role role){
        List<UserResponse> response = adminService.getAllUsers(role);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id){
        String response = adminService.deleteUser(id);
        return ResponseEntity.ok(response);
    }
}