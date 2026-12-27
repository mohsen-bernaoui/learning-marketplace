package io.github.mohsenbernaoui.learning.enrolment;

import java.time.Instant;

import io.github.mohsenbernaoui.learning.common.Problem;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Public: whoever holds the code (an employer, say) can check the certificate without an account. */
@RestController
class CertificateController {

    record Certificate(String student, String course, int lessons, Instant completedAt) {
    }

    private final EnrolmentRepository enrolments;

    CertificateController(EnrolmentRepository enrolments) {
        this.enrolments = enrolments;
    }

    @GetMapping("/certificates/{code}")
    Certificate verify(@PathVariable String code) {
        return enrolments.findByCertificateCode(code)
                .map(e -> new Certificate(e.studentName, e.courseTitle, e.completed.size(), e.completedAt))
                .orElseThrow(() -> Problem.notFound("The certificate"));
    }
}
