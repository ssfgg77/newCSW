package com.example.schwab.oauth;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;
import com.example.schwab.auth.UserEntity;
import com.example.schwab.auth.UserService;

@RestController
@RequestMapping("/oauth")
public class OAuthController {

    private final SchwabOAuthProperties properties;
    private final OAuthStateService stateService;
    private final UserService userService;
    private final SchwabConnectionRepository connectionRepository;
    private final RestClient restClient;

    public OAuthController(
            SchwabOAuthProperties properties,
            OAuthStateService stateService,
            UserService userService,
            SchwabConnectionRepository connectionRepository) {
        this.properties = properties;
        this.stateService = stateService;
        this.userService = userService;
        this.connectionRepository = connectionRepository;
        this.restClient = RestClient.create();
    }

    @GetMapping("/connect")
    public ResponseEntity<?> connect(HttpServletRequest request) {
        String state = stateService.createState(request.getSession(true));
        URI authorizeUri = UriComponentsBuilder.fromUriString(properties.getAuthorizeUrl())
                .queryParam("client_id", properties.getClientId())
                .queryParam("client_secret", properties.getClientSecret())
                .queryParam("redirect_uri", properties.getRedirectUri())
                .queryParam("state", state)
                .queryParamIfPresent("scope", Optional.ofNullable(properties.getScopes()))
                .build(true)
                .toUri();

        ResponseEntity<Void> response = restClient.get()
                .uri(authorizeUri)
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .headers(res.getHeaders())
                        .build());

        if (!response.getStatusCode().is3xxRedirection()) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Schwab authorize did not return redirect");
        }
        URI location = response.getHeaders().getLocation();
        if (location == null || !isAllowedRedirect(location)) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Invalid Schwab redirect location");
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
    }

    @GetMapping("/callback")
    public ResponseEntity<?> callback(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request) {
        if (error != null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/app.html?status=error"))
                    .build();
        }
        if (code == null || state == null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/app.html?status=error"))
                    .build();
        }
        boolean stateValid = stateService.consumeState(request.getSession(true), state);
        if (!stateValid) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/app.html?status=error"))
                    .build();
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/login.html"))
                    .build();
        }
        Optional<UserEntity> user = userService.findByEmail(authentication.getName());
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/login.html"))
                    .build();
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);

        TokenResponse tokenResponse;
        try {
            tokenResponse = restClient.post()
                    .uri(properties.getTokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientResponseException ex) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/app.html?status=error"))
                    .build();
        }

        if (tokenResponse == null || tokenResponse.access_token() == null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/app.html?status=error"))
                    .build();
        }

        SchwabConnection connection = connectionRepository.findByUserId(user.get().getId())
                .orElseGet(SchwabConnection::new);
        connection.setUserId(user.get().getId());
        connection.setStatus("CONNECTED");
        connection.setAccessTokenEnc(tokenResponse.access_token());
        connection.setRefreshTokenEnc(tokenResponse.refresh_token());
        connection.setScopes(tokenResponse.scope());
        if (tokenResponse.expires_in() != null) {
            connection.setExpiresAt(Instant.now().plusSeconds(tokenResponse.expires_in()));
        }
        if (connection.getCreatedAt() == null) {
            connection.setCreatedAt(Instant.now());
        }
        connection.setUpdatedAt(Instant.now());
        connectionRepository.save(connection);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create("/app.html?status=connected"))
                .build();
    }

    private boolean isAllowedRedirect(URI uri) {
        String host = uri.getHost();
        if (host == null) {
            return false;
        }
        String allowedHost = URI.create(properties.getAuthorizeUrl()).getHost();
        if (allowedHost != null && host.equalsIgnoreCase(allowedHost)) {
            return true;
        }
        return host.endsWith(".schwab.com") || host.endsWith(".schwabapi.com");
    }

    public record TokenResponse(
            String access_token,
            String refresh_token,
            Integer expires_in,
            String token_type,
            String scope) {}
}
