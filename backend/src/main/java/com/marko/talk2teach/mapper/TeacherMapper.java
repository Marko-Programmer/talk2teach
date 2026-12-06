package com.marko.talk2teach.mapper;

import com.marko.talk2teach.dto.teacher.TeacherInfoResponse;
import com.marko.talk2teach.dto.teacher.TeacherProfileResponse;
import com.marko.talk2teach.dto.teacher.TeacherUpdateRequest;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TeacherMapper {

    private final UserMapper userMapper;

    // Request


    public void updateTeacherFromRequest(TeacherProfile existingProfile, TeacherUpdateRequest request) {
        if (request == null) return;

        User user = existingProfile.getUser();
        if (user != null) {
            if (request.fullName() != null && !request.fullName().isBlank()) {
                user.setFullName(request.fullName());
            }
            if (request.phone() != null && !request.phone().isBlank()) {
                user.setPhone(request.phone());
            }
        }

        if (request.classrooms() != null) {
            existingProfile.setClassrooms(request.classrooms());
        }

        if (request.subjects() != null) {
            existingProfile.setSubjects(request.subjects());
        }

        if (request.homeroomClass() != null) {
            existingProfile.setHomeroomClass(request.homeroomClass());
        }
    }


    // Response

    public TeacherProfileResponse toTeacherProfileResponse(TeacherProfile teacherProfile) {
        return new TeacherProfileResponse(
                teacherProfile.getUser().getId(),
                teacherProfile.getId(),
                teacherProfile.getUser().getEmail(),
                teacherProfile.getUser().getFullName(),
                teacherProfile.getUser().getPhone(),
                List.copyOf(teacherProfile.getSubjects()),
                List.copyOf(teacherProfile.getClassrooms()),
                teacherProfile.getHomeroomClass()
        );
    }


    public TeacherInfoResponse toTeacherInfoResponse(TeacherProfile teacherProfile) {
        return new TeacherInfoResponse(
                teacherProfile.getId(),

                teacherProfile.getUser().getFullName(),
                teacherProfile.getUser().getEmail(),
                teacherProfile.getUser().getPhone(),

                teacherProfile.getClassrooms(),
                teacherProfile.getSubjects(),
                teacherProfile.getHomeroomClass()
        );
    }

}
