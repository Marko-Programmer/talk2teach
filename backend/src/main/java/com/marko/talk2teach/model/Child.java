package com.marko.talk2teach.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A pupil linked to a parent (docs/03 section 2.3). */
@Entity
@Table(name = "children")
@Getter
@Setter
@NoArgsConstructor
public class Child {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", nullable = false)
    private ParentProfile parent;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "class_group", nullable = false, length = 5)
    private String classGroup;
}
