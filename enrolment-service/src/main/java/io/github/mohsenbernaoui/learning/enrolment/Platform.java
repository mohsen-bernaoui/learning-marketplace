package io.github.mohsenbernaoui.learning.enrolment;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.mohsenbernaoui.learning.common.Problem;
import io.github.mohsenbernaoui.learning.common.ServiceClients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** The two other services this one needs. */
@Component
class Platform {

    record Lesson(long id, String title, String content) {
    }

    record Course(long id, String title, int priceCents, boolean published, String ownerId, List<Lesson> lessons) {
    }

    private record Receipt(String status) {
    }

    private final RestClient catalog;
    private final RestClient payments;

    Platform(ServiceClients clients, @Value("${learning.catalog-url}") String catalogUrl,
            @Value("${learning.payment-url}") String paymentUrl) {
        this.catalog = clients.to(catalogUrl);
        this.payments = clients.to(paymentUrl);
    }

    Course course(long id) {
        try {
            return catalog.get().uri("/internal/courses/{id}", id).retrieve().body(Course.class);
        } catch (HttpClientErrorException.NotFound missing) {
            throw Problem.notFound("The course");
        }
    }

    /** True when the money was taken, now or on an earlier attempt. */
    boolean charge(UUID reference, String studentId, int amountCents, String token) {
        try {
            return "SUCCEEDED".equals(payments.post().uri("/internal/charges")
                    .body(Map.of("reference", reference, "studentId", studentId, "amountCents", amountCents,
                            "token", token))
                    .retrieve().body(Receipt.class).status());
        } catch (HttpClientErrorException.Conflict busy) {
            throw Problem.conflict("This purchase is already being paid. Reload in a moment.");
        }
    }
}
