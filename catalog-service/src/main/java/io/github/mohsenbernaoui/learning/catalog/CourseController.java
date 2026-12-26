package io.github.mohsenbernaoui.learning.catalog;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.github.mohsenbernaoui.learning.common.CurrentUser;
import io.github.mohsenbernaoui.learning.common.Problem;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Transactional
class CourseController {

    record NewCourse(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 600) String summary,
            @Min(0) @Max(100000) int priceCents) {
    }

    record NewLesson(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 20000) String content) {
    }

    record Card(long id, String title, String summary, int priceCents, String instructor, boolean published,
            int lessons) {
        static Card of(Course c) {
            return new Card(c.id, c.title, c.summary, c.priceCents, c.ownerName, c.published, c.lessons.size());
        }
    }

    /** What anyone may see: lesson titles, never their content. */
    record Detail(Card course, List<String> outline) {
    }

    record FullLesson(long id, String title, String content) {
    }

    record Full(long id, String title, int priceCents, boolean published, String ownerId, List<FullLesson> lessons) {
    }

    private final CourseRepository courses;

    CourseController(CourseRepository courses) {
        this.courses = courses;
    }

    @GetMapping("/courses")
    List<Card> search(@RequestParam(defaultValue = "") String q) {
        return courses.search(q.trim()).stream().map(Card::of).toList();
    }

    @GetMapping("/courses/{id:[0-9]+}")
    Detail one(@PathVariable long id) {
        Course course = courses.findById(id).filter(c -> c.published)
                .orElseThrow(() -> Problem.notFound("The course"));
        return new Detail(Card.of(course), course.lessons.stream().map(l -> l.title).toList());
    }

    @GetMapping("/courses/mine")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    List<Card> mine(@AuthenticationPrincipal Jwt jwt) {
        return courses.findByOwnerIdOrderByIdDesc(jwt.getSubject()).stream().map(Card::of).toList();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INSTRUCTOR')")
    Card create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewCourse input) {
        CurrentUser user = CurrentUser.of(jwt);
        Course course = new Course();
        course.ownerId = user.id();
        course.ownerName = user.name();
        course.title = input.title().trim();
        course.summary = input.summary().trim();
        course.priceCents = input.priceCents();
        return Card.of(courses.save(course));
    }

    @PostMapping("/courses/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INSTRUCTOR')")
    Card addLesson(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody NewLesson input) {
        Course course = owned(jwt, id);
        Lesson lesson = new Lesson();
        lesson.course = course;
        lesson.position = course.lessons.size() + 1;
        lesson.title = input.title().trim();
        lesson.content = input.content();
        course.lessons.add(lesson);
        return Card.of(course);
    }

    @PutMapping("/courses/{id}/publish")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    Card publish(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        Course course = owned(jwt, id);
        if (course.lessons.isEmpty()) {
            throw Problem.conflict("Add a lesson before publishing.");
        }
        course.published = true;
        return Card.of(course);
    }

    /** For the enrolment service only. */
    @GetMapping("/internal/courses/{id}")
    Full full(@PathVariable long id) {
        Course c = courses.findById(id).orElseThrow(() -> Problem.notFound("The course"));
        return new Full(c.id, c.title, c.priceCents, c.published, c.ownerId,
                c.lessons.stream().map(l -> new FullLesson(l.id, l.title, l.content)).toList());
    }

    private Course owned(Jwt jwt, long id) {
        // Someone else's course looks like no course at all.
        return courses.findById(id).filter(c -> c.ownerId.equals(jwt.getSubject()))
                .orElseThrow(() -> Problem.notFound("The course"));
    }
}
