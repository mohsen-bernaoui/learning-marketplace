package io.github.mohsenbernaoui.learning.payment;

import org.springframework.stereotype.Component;

/**
 * Takes the place of a card processor so the platform runs without an account anywhere.
 * It moves no money and never sees card details: the token says which outcome to play.
 */
@Component
class StandInProvider {

    boolean charge(String token, int amountCents) {
        return "tok_visa".equals(token);
    }
}
