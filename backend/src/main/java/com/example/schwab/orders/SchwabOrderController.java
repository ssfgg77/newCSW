package com.example.schwab.orders;

import com.example.schwab.accounts.SchwabAccount;
import com.example.schwab.accounts.SchwabAccountRepository;
import com.example.schwab.auth.UserEntity;
import com.example.schwab.auth.UserService;
import com.example.schwab.oauth.SchwabConnection;
import com.example.schwab.oauth.SchwabConnectionRepository;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schwab/accounts/{accountId}/orders")
public class SchwabOrderController {

    private final UserService userService;
    private final SchwabConnectionRepository connectionRepository;
    private final SchwabAccountRepository accountRepository;
    private final SchwabOrderService orderService;
    private final OrderAuditService auditService;

    public SchwabOrderController(
            UserService userService,
            SchwabConnectionRepository connectionRepository,
            SchwabAccountRepository accountRepository,
            SchwabOrderService orderService,
            OrderAuditService auditService) {
        this.userService = userService;
        this.connectionRepository = connectionRepository;
        this.accountRepository = accountRepository;
        this.orderService = orderService;
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<?> listOrders(@PathVariable Long accountId) {
        Optional<UserEntity> user = currentUser();
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        Optional<SchwabConnection> connection =
                connectionRepository.findByUserId(user.get().getId());
        if (connection.isEmpty()) {
            return ResponseEntity.status(404).body("No Schwab connection");
        }
        Optional<SchwabAccount> account = accountRepository.findById(accountId);
        if (account.isEmpty()
                || !account.get().getConnectionId().equals(connection.get().getId())) {
            return ResponseEntity.status(404).body("Account not found");
        }
        return orderService.listOrders(connection.get(), account.get().getSchwabAccountId());
    }

    @PostMapping("/preview")
    public ResponseEntity<?> previewOrder(
            @PathVariable Long accountId,
            @RequestBody String body) {
        Optional<UserEntity> user = currentUser();
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        Optional<SchwabConnection> connection =
                connectionRepository.findByUserId(user.get().getId());
        if (connection.isEmpty()) {
            return ResponseEntity.status(404).body("No Schwab connection");
        }
        Optional<SchwabAccount> account = accountRepository.findById(accountId);
        if (account.isEmpty()
                || !account.get().getConnectionId().equals(connection.get().getId())) {
            return ResponseEntity.status(404).body("Account not found");
        }
        ResponseEntity<String> response =
                orderService.previewOrder(connection.get(), account.get().getSchwabAccountId(), body);
        auditService.record(
                user.get().getId(),
                account.get().getSchwabAccountId(),
                "PREVIEW",
                body,
                response.getBody(),
                response.getStatusCode().is2xxSuccessful() ? "SUCCESS" : "FAILURE");
        return response;
    }

    @PostMapping
    public ResponseEntity<?> placeOrder(
            @PathVariable Long accountId,
            @RequestBody String body) {
        Optional<UserEntity> user = currentUser();
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        Optional<SchwabConnection> connection =
                connectionRepository.findByUserId(user.get().getId());
        if (connection.isEmpty()) {
            return ResponseEntity.status(404).body("No Schwab connection");
        }
        Optional<SchwabAccount> account = accountRepository.findById(accountId);
        if (account.isEmpty()
                || !account.get().getConnectionId().equals(connection.get().getId())) {
            return ResponseEntity.status(404).body("Account not found");
        }
        ResponseEntity<String> response =
                orderService.placeOrder(connection.get(), account.get().getSchwabAccountId(), body);
        auditService.record(
                user.get().getId(),
                account.get().getSchwabAccountId(),
                "PLACE",
                body,
                response.getBody(),
                response.getStatusCode().is2xxSuccessful() ? "SUCCESS" : "FAILURE");
        return response;
    }

    private Optional<UserEntity> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        return userService.findByEmail(auth.getName());
    }
}
