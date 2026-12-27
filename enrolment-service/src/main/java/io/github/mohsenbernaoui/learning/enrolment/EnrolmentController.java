package io.github.mohsenbernaoui.learning.enrolment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

import io.github.mohsenbernaoui.learning.common.CurrentUser;
import io.github.mohsenbernaoui.learning.common.Problem;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class EnrolmentController {

    record Enrol(@Min(1) long courseId, String paymentToken) {
    }

    record Summary(UUID id, long courseId, String title, int lessons, int completed, String certificate) {
        static Summary of(Enrolment e) {
            return new Summary(e.id, e.courseId, e.courseTitle, e.lessonCount, e.completed.size(), e.certificateCode);
        }
    }

    record Lesson(long id, String title, String content, boolean done) {
    }

    record Study(Summary enrolment, List<Lesson> lessons) {
    }

    private final EnrolmentRepository enrolments;
    private final Platform platform;

    EnrolmentController(EnrolmentRepository enrolments, Platform platform) {
        this.enrolments = enrolments;
        this.platform = platform;
    }

    /** Safe to repeat. The enrolment id is what the payment is keyed on. */
    @PostMapping("/enrolments")
    Summary enrol(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Enrol input) {
        String student = jwt.getSubject();
        Platform.Course course = platform.course(input.courseId());
        if (!course.published()) {
            throw Problem.notFound("The course");
        }
        if (course.ownerId().equals(student)) {
            throw Problem.conflict("You teach this course.");
        }
        Enrolment enrolment = findOrStart(student, course);
        if (enrolment.active) {
            return Summary.of(enrolment);
        }
        // The price comes from the catalog, never from the browser.
        if (course.priceCents() > 0) {
            if (input.paymentToken() == null || input.paymentToken().isBlank()) {
                throw Problem.badRequest("Choose a payment card.");
            }
            if (!platform.charge(enrolment.id, student, course.priceCents(), input.paymentToken())) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                        "The card was declined. Nothing was charged.");
            }
        }
        enrolment.priceCents = course.priceCents();
        enrolment.lessonCount = course.lessons().size();
        enrolment.active = true;
        return Summary.of(enrolments.save(enrolment));
    }

    @GetMapping("/enrolments")
    List<Summary> mine(@AuthenticationPrincipal Jwt jwt) {
        return enrolments.findByStudentIdAndActiveTrueOrderByCreatedAtDesc(jwt.getSubject())
                .stream().map(Summary::of).toList();
    }

    @GetMapping("/enrolments/{id}")
    Study study(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        Enrolment enrolment = owned(jwt, id);
        return view(enrolment, platform.course(enrolment.courseId));
    }

    @PutMapping("/enrolments/{id}/lessons/{lessonId}")
    Study complete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable long lessonId) {
        Enrolment enrolment = owned(jwt, id);
        Platform.Course course = platform.course(enrolment.courseId);
        if (course.lessons().stream().noneMatch(l -> l.id() == lessonId)) {
            throw Problem.notFound("The lesson");
        }
        enrolment.lessonCount = course.lessons().size();
        enrolment.completed.add(lessonId);
        enrolment.awardIfFinished(course.lessons().stream().map(Platform.Lesson::id).collect(Collectors.toSet()),
                CurrentUser.of(jwt).name(), Instant.now());
        return view(enrolments.save(enrolment), course);
    }

    private Study view(Enrolment e, Platform.Course course) {
        return new Study(Summary.of(e), course.lessons().stream()
                .map(l -> new Lesson(l.id(), l.title(), l.content(), e.completed.contains(l.id()))).toList());
    }

    private Enrolment owned(Jwt jwt, UUID id) {
        return enrolments.findById(id).filter(e -> e.active && e.studentId.equals(jwt.getSubject()))
                .orElseThrow(() -> Problem.notFound("The enrolment"));
    }

    private Enrolment findOrStart(String student, Platform.Course course) {
        return enrolments.findByStudentIdAndCourseId(student, course.id()).orElseGet(() -> {
            Enrolment fresh = new Enrolment();
            fresh.id = UUID.randomUUID();
            fresh.studentId = student;
            fresh.courseId = course.id();
            fresh.courseTitle = course.title();
            fresh.priceCents = course.priceCents();
            fresh.createdAt = Instant.now();
            try {
                return enrolments.saveAndFlush(fresh);
            } catch (DataIntegrityViolationException alreadyStarted) {
                return enrolments.findByStudentIdAndCourseId(student, course.id()).orElseThrow();
            }
        });
    }
}
