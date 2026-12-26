package io.github.mohsenbernaoui.learning.payment;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class Charge {

    enum Status { PENDING, SUCCEEDED, DECLINED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    UUID reference;
    String studentId;
    int amountCents;
    @Enumerated(EnumType.STRING)
    Status status;
    Instant createdAt;
}
