package com.marko.talk2teach.dto.teacher;

import java.util.List;

/**
 * What parents see in the teacher directory (docs/05 section 4.2): no e-mail, no phone (TC-SEC-04).
 * freeSlotsNext14Days from docs/05 is added with the directory story.
 */
public record TeacherSummaryResponse(
        Long teacherId,
        String fullName,
        List<String> subjects,
        List<String> classrooms,
        String homeroomClass
) {
}
