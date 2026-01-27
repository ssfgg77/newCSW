package com.example.schwab.oauth;

import com.example.schwab.auth.UserEntity;
import com.example.schwab.auth.UserService;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schwab")
public class SchwabConnectionController {

    private final SchwabConnectionRepository connectionRepository;
    private final UserService userService;

    public SchwabConnectionController(
            SchwabConnectionRepository connectionRepository,
            UserService userService) {
        this.connectionRepository = connectionRepository;
        this.userService = userService;
    }

    @PostMapping("/disconnect")
    public ResponseEntity<Void> disconnect() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        Optional<UserEntity> user = userService.findByEmail(auth.getName());
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        connectionRepository.findByUserId(user.get().getId()).ifPresent(connection -> {
            connection.setStatus("DISCONNECTED");
            connection.setAccessTokenEnc(null);
            connection.setRefreshTokenEnc(null);
            connection.setExpiresAt(null);
            connection.setUpdatedAt(Instant.now());
            connectionRepository.save(connection);
        });
        return ResponseEntity.noContent().build();
    }
}
