package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.entity.User;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class JpaRepositoryTest {
    @Inject
    UserRepository userRepository;

    @Inject
    AllowedEmailRepository allowedEmailRepository;

    @Test
    @TestTransaction
    void findByEmailFindsStoredUserAndReturnsEmptyForMissingEmail() {
        User user = User.builder()
                .email("repository-user@example.com")
                .password("password123")
                .build();
        userRepository.persistAndFlush(user);

        assertTrue(userRepository.findByEmail(user.getEmail()).isPresent());
        assertEquals(user.getId(), userRepository.findByEmail(user.getEmail()).orElseThrow().getId());
        assertEquals(User.Role.USER, userRepository.findByEmail(user.getEmail()).orElseThrow().getRole());
        assertFalse(userRepository.findByEmail("missing@example.com").isPresent());
    }

    @Test
    @TestTransaction
    void allowedEmailsAreFoundByEmailAndListedLatestFirst() {
        AllowedEmail earlier = AllowedEmail.builder()
                .email("repository-earlier@example.com")
                .createdAt(Instant.parse("2026-12-15T10:00:00Z"))
                .build();
        AllowedEmail later = AllowedEmail.builder()
                .email("repository-later@example.com")
                .createdAt(Instant.parse("2026-12-16T10:00:00Z"))
                .build();
        allowedEmailRepository.persist(earlier);
        allowedEmailRepository.persistAndFlush(later);

        assertEquals(earlier.getId(), allowedEmailRepository.findByEmail(earlier.getEmail()).orElseThrow().getId());
        assertFalse(allowedEmailRepository.findByEmail("repository-missing@example.com").isPresent());
        List<String> emails = allowedEmailRepository.listLatestFirst().stream()
                .map(AllowedEmail::getEmail)
                .filter(email -> email.startsWith("repository-"))
                .toList();
        assertEquals(List.of(later.getEmail(), earlier.getEmail()), emails);
    }
}
