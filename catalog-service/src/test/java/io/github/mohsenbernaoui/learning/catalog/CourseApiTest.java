package io.github.mohsenbernaoui.learning.catalog;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CourseApiTest extends ServiceTest {

    private static final String COURSE = """
            {"title":"Docker basics","summary":"Containers from zero","priceCents":1500}""";
    private static final String LESSON = """
            {"title":"Images","content":"SECRET lesson text"}""";

    private int create(String owner) throws Exception {
        String body = mvc.perform(post("/courses").with(as(owner, "INSTRUCTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void onlyInstructorsCreateCourses() throws Exception {
        mvc.perform(post("/courses").contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/courses").with(as("sam")).contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isForbidden());
    }

    @Test
    void aCourseIsHiddenUntilPublishedAndNeverShowsLessonText() throws Exception {
        int id = create("tara");
        mvc.perform(get("/courses/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(put("/courses/{id}/publish", id).with(as("tara", "INSTRUCTOR")))
                .andExpect(status().isConflict());
        mvc.perform(post("/courses/{id}/lessons", id).with(as("tara", "INSTRUCTOR"))
                .contentType(MediaType.APPLICATION_JSON).content(LESSON)).andExpect(status().isCreated());
        mvc.perform(put("/courses/{id}/publish", id).with(as("tara", "INSTRUCTOR"))).andExpect(status().isOk());

        String open = mvc.perform(get("/courses/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.outline[0]").value("Images"))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(open).doesNotContain("SECRET");
        mvc.perform(get("/internal/courses/{id}", id).with(as("sam"))).andExpect(status().isForbidden());
    }

    @Test
    void anotherInstructorCannotTouchIt() throws Exception {
        int id = create("tara");
        mvc.perform(post("/courses/{id}/lessons", id).with(as("omar", "INSTRUCTOR"))
                .contentType(MediaType.APPLICATION_JSON).content(LESSON)).andExpect(status().isNotFound());
        mvc.perform(put("/courses/{id}/publish", id).with(as("omar", "INSTRUCTOR")))
                .andExpect(status().isNotFound());
    }
}
