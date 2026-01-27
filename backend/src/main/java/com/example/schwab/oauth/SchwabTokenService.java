package com.example.schwab.oauth;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class SchwabTokenService {

    private final SchwabOAuthProperties properties;
    private final RestClient restClient;

    public SchwabTokenService(SchwabOAuthProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.clone().build();
    }

    public TokenResponse refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_code");
        form.add("refresh_code", refreshToken);
        try {
            return restClient.post()
                    .uri(properties.getTokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            boolean invalidGrant = body != null && body.contains("invalid_grant");
            throw new TokenRefreshException("Token refresh failed", invalidGrant, ex);
        }
    }
}
