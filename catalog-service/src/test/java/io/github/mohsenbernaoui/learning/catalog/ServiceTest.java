package io.github.mohsenbernaoui.learning.catalog;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mariadb.MariaDBContainer;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** The real service against a real MariaDB; only the token and the other services are stood in for. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ServiceTest {

    @ServiceConnection
    static final MariaDBContainer DATABASE = new MariaDBContainer("mariadb:11.8");

    static {
        DATABASE.start();
    }

    @Autowired
    MockMvc mvc;

    static JwtRequestPostProcessor as(String userId, String... roles) {
        return jwt().jwt(token -> token.subject(userId).claim("name", "Test " + userId))
                .authorities(List.of(roles).stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                        .toArray(SimpleGrantedAuthority[]::new));
    }
}
