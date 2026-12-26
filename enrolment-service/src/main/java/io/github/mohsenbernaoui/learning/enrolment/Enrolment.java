package io.github.mohsenbernaoui.learning.enrolment;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;

@Entity
class Enrolment {

    @Id
    UUID id;
    String studentId;
    long courseId;
    String courseTitle;
    int priceCents;
    int lessonCount;
    boolean active;
    Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "completed_lesson", joinColumns = @JoinColumn(name = "enrolment_id"))
    @Column(name = "lesson_id")
    Set<Long> completed = new HashSet<>();
}
