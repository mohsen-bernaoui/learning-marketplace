package io.github.mohsenbernaoui.learning.enrolment;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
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
    /** As it was on the token when the certificate was earned. */
    String studentName;
    Instant completedAt;
    String certificateCode;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "completed_lesson", joinColumns = @JoinColumn(name = "enrolment_id"))
    @Column(name = "lesson_id")
    Set<Long> completed = new HashSet<>();

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Issues the certificate once, when every lesson of the course is done. It records what was
     * finished then, so lessons added to the course later do not take it back.
     */
    void awardIfFinished(Set<Long> courseLessons, String name, Instant now) {
        if (certificateCode != null || courseLessons.isEmpty() || !completed.containsAll(courseLessons)) {
            return;
        }
        byte[] code = new byte[12];
        RANDOM.nextBytes(code);
        certificateCode = HexFormat.of().formatHex(code);
        studentName = name;
        completedAt = now;
    }
}
