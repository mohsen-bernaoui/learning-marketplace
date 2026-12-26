package io.github.mohsenbernaoui.learning.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ChargeRepository extends JpaRepository<Charge, Long> {

    Optional<Charge> findByReferenceAndStatusNot(UUID reference, Charge.Status status);

    List<Charge> findByStudentIdOrderByIdDesc(String studentId);
}
