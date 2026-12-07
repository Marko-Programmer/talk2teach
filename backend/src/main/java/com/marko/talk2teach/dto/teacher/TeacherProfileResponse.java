package com.marko.talk2teach.dto.teacher;

import java.util.List;

/** Own cabinet / admin view of a teacher (docs/05 section 4.2). */
public record TeacherProfileResponse(
        Long userId,
        Long teacherId,
        String email,
        String fullName,
        String phone,
        List<String> subjects,
        List<String> classrooms,
        String homeroomClass
) {
}
