package io.github.mohsenbernaoui.learning.common;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls another service signed in as this service, never as the user. */
@Component
public class ServiceClients {

    private final ObjectProvider<ClientRegistrationRepository> registrations;
    private final ObjectProvider<OAuth2AuthorizedClientService> authorized;

    ServiceClients(ObjectProvider<ClientRegistrationRepository> registrations,
            ObjectProvider<OAuth2AuthorizedClientService> authorized) {
        this.registrations = registrations;
        this.authorized = authorized;
    }

    public RestClient to(String baseUrl) {
        var signIn = new OAuth2ClientHttpRequestInterceptor(new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations.getObject(), authorized.getObject()));
        Authentication self = new AnonymousAuthenticationToken("service", "service",
                AuthorityUtils.createAuthorityList("ROLE_service"));
        signIn.setClientRegistrationIdResolver(request -> "platform");
        signIn.setPrincipalResolver(request -> self);
        var requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().requestFactory(requests).baseUrl(baseUrl).requestInterceptor(signIn).build();
    }
}
