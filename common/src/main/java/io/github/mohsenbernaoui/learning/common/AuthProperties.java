package io.github.mohsenbernaoui.learning.common;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param issuer what tokens carry as {@code iss}: the Keycloak address the browser uses
 * @param jwkSetUri where this service fetches the signing keys, which may be a different host
 * @param audience the {@code aud} value a token needs to be accepted
 * @param publicGet paths that may be read without signing in
 */
@ConfigurationProperties("learning.auth")
public record AuthProperties(String issuer, String jwkSetUri, String audience,
        @DefaultValue List<String> publicGet) {
}
