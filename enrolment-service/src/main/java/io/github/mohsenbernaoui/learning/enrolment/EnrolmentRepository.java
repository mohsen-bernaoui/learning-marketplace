package io.github.mohsenbernaoui.learning.enrolment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface EnrolmentRepository extends JpaRepository<Enrolment, UUID> {

    Optional<Enrolment> findByStudentIdAndCourseId(String studentId, long courseId);

    List<Enrolment> findByStudentIdAndActiveTrueOrderByCreatedAtDesc(String studentId);

    Optional<Enrolment> findByCertificateCode(String certificateCode);
}
