package io.github.mohsenbernaoui.learning.common;

import org.springframework.security.oauth2.jwt.Jwt;

/** The signed-in person, as read from their verified token. */
public record CurrentUser(String id, String name) {

    public static CurrentUser of(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        return new CurrentUser(jwt.getSubject(),
                name == null || name.isBlank() ? jwt.getClaimAsString("preferred_username") : name);
    }
}
