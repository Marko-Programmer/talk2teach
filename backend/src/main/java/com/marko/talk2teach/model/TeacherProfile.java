package com.marko.talk2teach.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Teacher-specific data (docs/03 section 2.4). Subjects and classrooms are value collections. */
@Entity
@Table(name = "teacher_profiles")
@Getter
@Setter
@NoArgsConstructor
public class TeacherProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "homeroom_class", length = 5)
    private String homeroomClass;

    @ElementCollection
    @CollectionTable(name = "teacher_subjects", joinColumns = @JoinColumn(name = "teacher_id"))
    @Column(name = "subject", nullable = false, length = 50)
    private List<String> subjects = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "teacher_classrooms", joinColumns = @JoinColumn(name = "teacher_id"))
    @Column(name = "classroom", nullable = false, length = 20)
    private List<String> classrooms = new ArrayList<>();
}
