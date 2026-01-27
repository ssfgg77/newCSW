package com.example.schwab.oauth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchwabConnectionRepository extends JpaRepository<SchwabConnection, Long> {
    Optional<SchwabConnection> findByUserId(Long userId);
}
