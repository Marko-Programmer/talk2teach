package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.timeslot.TimeSlotRequest;
import com.marko.talk2teach.dto.timeslot.TimeSlotResponse;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.TeacherService;
import com.marko.talk2teach.service.TimeSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Consultation slots (docs/05 section 3.4): the teacher's own slots and free slots for parents. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/teachers")
public class TeacherSlotController {

    private final TimeSlotService timeSlotService;
    private final TeacherService teacherService;

    @GetMapping("/me/slots")
    @PreAuthorize("hasRole('TEACHER')")
    public List<TimeSlotResponse> getMySlots(@AuthenticationPrincipal CurrentUser me) {
        return teacherService.getMySlots(me.id());
    }

    @PostMapping("/me/slots")
    @PreAuthorize("hasRole('TEACHER')")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeSlotResponse createSlot(@AuthenticationPrincipal CurrentUser me,
                                       @RequestBody TimeSlotRequest request) {
        return timeSlotService.createTimeSlot(me.id(), request);
    }

    @DeleteMapping("/me/slots/{slotId}")
    @PreAuthorize("hasRole('TEACHER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSlot(@AuthenticationPrincipal CurrentUser me, @PathVariable Long slotId) {
        timeSlotService.deleteTimeSlot(me.id(), slotId);
    }

    @GetMapping("/{teacherId}/available-slots")
    @PreAuthorize("hasRole('PARENT')")
    public List<TimeSlotResponse> getAvailableSlots(@PathVariable Long teacherId) {
        return timeSlotService.getAvailableSlots(teacherId);
    }
}
