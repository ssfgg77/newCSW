package com.example.schwab.oauth;

import com.example.schwab.auth.UserEntity;
import com.example.schwab.auth.UserService;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OAuthCallbackTests {

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void callbackExchangesCodeAndStoresTokens() {
        SchwabOAuthProperties properties = baseProperties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);

        UserService userService = mock(UserService.class);
        SchwabConnectionRepository connectionRepository = mock(SchwabConnectionRepository.class);
        when(connectionRepository.findByUserId(42L)).thenReturn(Optional.empty());
        when(connectionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OAuthStateService stateService = new OAuthStateService(300);
        OAuthController controller = new OAuthController(
                properties,
                stateService,
                userService,
                connectionRepository,
                RestClient.builder(restTemplate));

        UserEntity user = new UserEntity();
        user.setId(42L);
        user.setEmail("user@example.com");
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        MockHttpServletRequest request = new MockHttpServletRequest();
        String state = stateService.createState(request.getSession(true));
        String code = "auth-code";
        SecurityContextHolder.getContext()
                .setAuthentication(new TestingAuthenticationToken("user@example.com", "n/a", "ROLE_USER"));

        server.expect(requestTo(properties.getTokenUrl()))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formDataContains(Map.of(
                        "grant_type", "authorization_code",
                        "code", code)))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(withSuccess("""
                        {"access_token":"access","refresh_token":"refresh","expires_in":3600,"scope":"trade"}
                        """, MediaType.APPLICATION_JSON));

        ResponseEntity<?> response = controller.callback(null, code, state, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(response.getHeaders().getLocation())
                .isEqualTo(URI.create("/app.html?status=connected"));
        var captor = forClass(SchwabConnection.class);
        verify(connectionRepository).save(captor.capture());
        SchwabConnection saved = captor.getValue();
        assertThat(saved.getAccessTokenEnc()).isEqualTo("access");
        assertThat(saved.getRefreshTokenEnc()).isEqualTo("refresh");
        assertThat(saved.getStatus()).isEqualTo("CONNECTED");
        assertThat(saved.getUserId()).isEqualTo(42L);
        server.verify();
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
