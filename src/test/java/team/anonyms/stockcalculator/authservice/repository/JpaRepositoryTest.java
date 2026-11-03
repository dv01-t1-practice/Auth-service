package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class JpaRepositoryTest {
    @Inject
    UserRepository userRepository;

    @Inject
    EmailCodeRepository emailCodeRepository;

    @Test
    @TestTransaction
    void findByEmailFindsStoredUserAndReturnsEmptyForMissingEmail() {
        User user = User.builder()
                .email("repository-user@example.com")
                .password("password123")
                .isVerified(false)
                .build();
        userRepository.persistAndFlush(user);

        assertTrue(userRepository.findByEmail(user.getEmail()).isPresent());
        assertEquals(user.getId(), userRepository.findByEmail(user.getEmail()).orElseThrow().getId());
        assertFalse(userRepository.findByEmail("missing@example.com").isPresent());
    }

    @Test
    @TestTransaction
    void findByUserFindsStoredEmailCodeAndReturnsNullForUserWithoutCode() {
        User owner = User.builder()
                .email("code-owner@example.com")
                .password("password123")
                .isVerified(false)
                .build();
        User anotherUser = User.builder()
                .email("without-code@example.com")
                .password("password123")
                .isVerified(false)
                .build();
        userRepository.persist(owner);
        userRepository.persist(anotherUser);
        EmailCode code = EmailCode.builder()
                .user(owner)
                .code("ABC123")
                .expiration(Instant.now().plusSeconds(300))
                .build();
        emailCodeRepository.persistAndFlush(code);

        assertSame(code, emailCodeRepository.findByUser(owner));
        assertNull(emailCodeRepository.findByUser(anotherUser));
    }
}
