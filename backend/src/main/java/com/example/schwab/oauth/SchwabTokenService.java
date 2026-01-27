package com.example.schwab.oauth;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
public class SchwabTokenService {

    private final SchwabOAuthProperties properties;
    private final RestClient restClient;

    public SchwabTokenService(SchwabOAuthProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.create();
    }

    public TokenResponse refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_code");
        form.add("refresh_code", refreshToken);
        return restClient.post()
                .uri(properties.getTokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);
    }
}
