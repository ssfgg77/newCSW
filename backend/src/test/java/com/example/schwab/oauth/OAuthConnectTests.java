package com.example.schwab.oauth;

import com.example.schwab.auth.UserService;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class OAuthConnectTests {

    @Test
    void connectRedirectsWhenLocationAllowed() {
        SchwabOAuthProperties properties = baseProperties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        OAuthController controller = buildController(properties, restTemplate);
        URI location = URI.create("https://login.schwabapi.com/lms?ticket=abc");

        server.expect(requestTo(containsString(properties.getAuthorizeUrl())))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("client_id", "client123"))
                .andExpect(queryParam("client_secret", "secret"))
                .andExpect(queryParam("redirect_uri", "https://local.example/callback"))
                .andExpect(queryParam("state", not(isEmptyOrNullString())))
                .andExpect(queryParam("scope", "trade"))
                .andRespond(withStatus(HttpStatus.FOUND).location(location));

        ResponseEntity<?> response = controller.connect(new MockHttpServletRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(response.getHeaders().getLocation()).isEqualTo(location);
        server.verify();
    }

    @Test
    void connectRejectsDisallowedLocation() {
        SchwabOAuthProperties properties = baseProperties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        OAuthController controller = buildController(properties, restTemplate);
        URI location = URI.create("https://evil.example.com/callback");

        server.expect(requestTo(containsString(properties.getAuthorizeUrl())))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.FOUND).location(location));

        ResponseEntity<?> response = controller.connect(new MockHttpServletRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    @Test
    void connectRejectsNonRedirectStatus() {
        SchwabOAuthProperties properties = baseProperties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        OAuthController controller = buildController(properties, restTemplate);

        server.expect(requestTo(containsString(properties.getAuthorizeUrl())))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK));

        ResponseEntity<?> response = controller.connect(new MockHttpServletRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    private static OAuthController buildController(SchwabOAuthProperties properties, RestTemplate restTemplate) {
        OAuthStateService stateService = new OAuthStateService(300);
        return new OAuthController(
                properties,
                stateService,
                mock(UserService.class),
                mock(SchwabConnectionRepository.class),
                RestClient.builder(restTemplate));
    }

    private static SchwabOAuthProperties baseProperties() {
        SchwabOAuthProperties properties = new SchwabOAuthProperties();
        properties.setAuthorizeUrl("https://auth.schwab.com/oauth/authorize");
        properties.setTokenUrl("https://auth.schwab.com/oauth/token");
        properties.setRedirectUri("https://local.example/callback");
        properties.setClientId("client123");
        properties.setClientSecret("secret");
        properties.setScopes("trade");
        return properties;
    }
}
