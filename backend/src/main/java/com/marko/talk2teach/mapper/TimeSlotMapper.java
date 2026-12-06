package com.marko.talk2teach.mapper;

import com.marko.talk2teach.dto.timeslot.TimeSlotRequest;
import com.marko.talk2teach.dto.timeslot.TimeSlotResponse;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.TimeSlot;
import org.springframework.stereotype.Component;

@Component
public class TimeSlotMapper {

    public TimeSlot toTimeSlot(TimeSlotRequest request, TeacherProfile teacher) {
        if (request == null) return null;

        TimeSlot timeSlot = new TimeSlot();
        timeSlot.setStartAt(request.startDateTime());
        timeSlot.setEndAt(request.endDateTime());
        timeSlot.setClassroom(request.classRoom());

        timeSlot.setTeacher(teacher);

        return timeSlot;
    }

    public TimeSlotResponse toResponse(TimeSlot timeSlot){
        if (timeSlot == null) return null;

        return new TimeSlotResponse(
            timeSlot.getId(),
            timeSlot.getStartAt(),
            timeSlot.getEndAt(),
            timeSlot.getClassroom(),
            timeSlot.getStatus());
    }

}
