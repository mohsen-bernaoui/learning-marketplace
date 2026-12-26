package io.github.mohsenbernaoui.learning.payment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import io.github.mohsenbernaoui.learning.common.Problem;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChargeController {

    record NewCharge(@NotNull UUID reference, @NotBlank String studentId, @Min(1) int amountCents,
            @NotBlank String token) {
    }

    record Receipt(long id, UUID reference, int amountCents, Charge.Status status, Instant createdAt) {
        static Receipt of(Charge c) {
            return new Receipt(c.id, c.reference, c.amountCents, c.status, c.createdAt);
        }
    }

    private final ChargeRepository charges;
    private final StandInProvider provider;

    ChargeController(ChargeRepository charges, StandInProvider provider) {
        this.charges = charges;
        this.provider = provider;
    }

    /**
     * Safe to repeat. Deliberately not one transaction: the pending row is committed before the
     * provider is called, so a second request finds it and cannot charge alongside.
     */
    @PostMapping("/internal/charges")
    Receipt charge(@Valid @RequestBody NewCharge input) {
        var live = charges.findByReferenceAndStatusNot(input.reference(), Charge.Status.DECLINED);
        if (live.isPresent()) {
            Charge existing = live.get();
            if (existing.status == Charge.Status.PENDING || existing.amountCents != input.amountCents()) {
                throw Problem.conflict("This purchase is already being paid.");
            }
            return Receipt.of(existing);
        }
        Charge charge = new Charge();
        charge.reference = input.reference();
        charge.studentId = input.studentId();
        charge.amountCents = input.amountCents();
        charge.status = Charge.Status.PENDING;
        charge.createdAt = Instant.now();
        charge = charges.saveAndFlush(charge);

        charge.status = provider.charge(input.token(), input.amountCents())
                ? Charge.Status.SUCCEEDED
                : Charge.Status.DECLINED;
        return Receipt.of(charges.save(charge));
    }

    @GetMapping("/payments")
    List<Receipt> mine(@AuthenticationPrincipal Jwt jwt) {
        return charges.findByStudentIdOrderByIdDesc(jwt.getSubject()).stream().map(Receipt::of).toList();
    }
}
