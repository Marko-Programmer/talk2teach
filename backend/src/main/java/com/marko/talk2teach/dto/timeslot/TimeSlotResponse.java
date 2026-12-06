package com.marko.talk2teach.dto.timeslot;

import com.marko.talk2teach.model.SlotStatus;

import java.time.LocalDateTime;

public record TimeSlotResponse(
        Long id,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        String classRoom,
        SlotStatus status
) {}
