package io.github.mohsenbernaoui.learning.enrolment;

import java.util.List;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnrolmentApiTest extends ServiceTest {

    @MockitoBean
    Platform platform;

    private final List<Platform.Lesson> lessons = List.of(new Platform.Lesson(1, "One", "text"),
            new Platform.Lesson(2, "Two", "text"));

    @BeforeEach
    void courses() {
        when(platform.course(10)).thenReturn(new Platform.Course(10, "Free", 0, true, "tara", lessons));
        when(platform.course(20)).thenReturn(new Platform.Course(20, "Paid", 1500, true, "tara", lessons));
        when(platform.course(30)).thenReturn(new Platform.Course(30, "Draft", 0, false, "tara", lessons));
    }

    private ResultActions enrol(String student, long course, String token) throws Exception {
        return mvc.perform(post("/enrolments").with(as(student)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"courseId":%d,"paymentToken":%s,"priceCents":1}"""
                        .formatted(course, token == null ? "null" : "\"" + token + "\"")));
    }

    @Test
    void aFreeCourseNeedsNoPayment() throws Exception {
        enrol("ana", 10, null).andExpect(status().isOk());
        verify(platform, never()).charge(any(), eq("ana"), anyInt(), any());
    }

    @Test
    void thePriceIsTheCatalogsAndADeclineEnrolsNobody() throws Exception {
        enrol("ben", 20, null).andExpect(status().isBadRequest());
        when(platform.charge(any(), eq("ben"), eq(1500), eq("tok_declined"))).thenReturn(false);
        enrol("ben", 20, "tok_declined").andExpect(status().isPaymentRequired());
        mvc.perform(get("/enrolments").with(as("ben"))).andExpect(jsonPath("$").isEmpty());

        when(platform.charge(any(), eq("ben"), eq(1500), eq("tok_visa"))).thenReturn(true);
        enrol("ben", 20, "tok_visa").andExpect(status().isOk());
        enrol("ben", 20, "tok_visa").andExpect(status().isOk());
        verify(platform, times(1)).charge(any(), eq("ben"), eq(1500), eq("tok_visa"));
    }

    @Test
    void draftsAndYourOwnCourseCannotBeBought() throws Exception {
        enrol("cleo", 30, null).andExpect(status().isNotFound());
        enrol("tara", 10, null).andExpect(status().isConflict());
    }

    @Test
    void finishingEveryLessonEarnsACertificateAnyoneCanCheck() throws Exception {
        String id = JsonPath.read(enrol("finn", 10, null).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(put("/enrolments/{id}/lessons/1", id).with(as("finn")))
                .andExpect(jsonPath("$.enrolment.certificate").doesNotExist());
        String finished = mvc.perform(put("/enrolments/{id}/lessons/2", id).with(as("finn")))
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(finished, "$.enrolment.certificate");
        mvc.perform(put("/enrolments/{id}/lessons/1", id).with(as("finn")))
                .andExpect(jsonPath("$.enrolment.certificate").value(code));

        // No sign-in to check it, and it says who finished what without exposing the account.
        mvc.perform(get("/certificates/{code}", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student").value("Test finn"))
                .andExpect(jsonPath("$.course").value("Free"))
                .andExpect(jsonPath("$.lessons").value(2))
                .andExpect(jsonPath("$.studentId").doesNotExist());
        mvc.perform(get("/certificates/{code}", "0".repeat(24))).andExpect(status().isNotFound());
    }

    @Test
    void lessonsAndProgressBelongToTheStudent() throws Exception {
        String id = JsonPath.read(enrol("dana", 10, null).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(get("/enrolments/{id}", id).with(as("eve"))).andExpect(status().isNotFound());
        mvc.perform(put("/enrolments/{id}/lessons/99", id).with(as("dana"))).andExpect(status().isNotFound());
        mvc.perform(put("/enrolments/{id}/lessons/1", id).with(as("dana")))
                .andExpect(jsonPath("$.enrolment.completed").value(1))
                .andExpect(jsonPath("$.lessons[0].done").value(true));
    }
}
