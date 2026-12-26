package io.github.mohsenbernaoui.learning.payment;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChargeApiTest extends ServiceTest {

    @Autowired
    ChargeRepository charges;

    private ResultActions charge(UUID reference, int cents, String token) throws Exception {
        return mvc.perform(post("/internal/charges").with(as("enrolment", "service"))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"reference":"%s","studentId":"sam","amountCents":%d,"token":"%s"}"""
                        .formatted(reference, cents, token)));
    }

    private long taken(UUID reference) {
        return charges.findAll().stream()
                .filter(c -> c.reference.equals(reference) && c.status == Charge.Status.SUCCEEDED).count();
    }

    @Test
    void repeatingAChargeTakesTheMoneyOnce() throws Exception {
        UUID purchase = UUID.randomUUID();
        charge(purchase, 1500, "tok_visa").andExpect(jsonPath("$.status").value("SUCCEEDED"));
        charge(purchase, 1500, "tok_visa").andExpect(jsonPath("$.status").value("SUCCEEDED"));
        charge(purchase, 9900, "tok_visa").andExpect(status().isConflict());
        assertThat(taken(purchase)).isEqualTo(1);
    }

    @Test
    void aDeclinedCardCanBeReplaced() throws Exception {
        UUID purchase = UUID.randomUUID();
        charge(purchase, 1500, "tok_declined").andExpect(jsonPath("$.status").value("DECLINED"));
        charge(purchase, 1500, "tok_visa").andExpect(jsonPath("$.status").value("SUCCEEDED"));
        assertThat(taken(purchase)).isEqualTo(1);
    }

    @Test
    void simultaneousRequestsTakeTheMoneyOnce() throws Exception {
        UUID purchase = UUID.randomUUID();
        var pool = Executors.newFixedThreadPool(8);
        List<Future<Integer>> all = IntStream.range(0, 16).mapToObj(i -> pool.submit(
                () -> charge(purchase, 1500, "tok_visa").andReturn().getResponse().getStatus())).toList();
        for (Future<Integer> one : all) {
            // Paid, or told it is already being paid. Never a server error.
            assertThat(one.get()).isIn(200, 409);
        }
        pool.shutdown();
        assertThat(taken(purchase)).isEqualTo(1);
    }

    @Test
    void onlyAServiceMayCharge() throws Exception {
        mvc.perform(post("/internal/charges").with(as("sam")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }
}
