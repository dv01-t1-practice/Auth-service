package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.smallrye.reactive.messaging.memory.InMemorySink;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.eclipse.microprofile.reactive.messaging.spi.Connector;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.Constants;
import team.anonyms.stockcalculator.authservice.dto.service.kafka.EmailMessage;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class VerificationServicePersistenceTest {
    @Inject
    VerificationService verificationService;

    @Inject
    UserRepository userRepository;

    @Inject
    EmailCodeRepository emailCodeRepository;

    @Inject
    @Connector("smallrye-in-memory")
    InMemoryConnector connector;

    @Test
    @TestTransaction
    void sendEmailCodePersistsCodeAndPublishesMatchingMessage() {
        User user = persistUser("send-code@example.com");
        InMemorySink<EmailMessage> sink = connector.sink("notification-messages");
        int messagesBefore = sink.received().size();
        Instant before = Instant.now();

        verificationService.sendEmailCode(user.getId());

        Instant after = Instant.now();
        EmailCode storedCode = emailCodeRepository.findByUser(user);
        assertNotNull(storedCode);
        assertTrue(storedCode.getCode().matches("[A-Z0-9]{6}"));
        assertFalse(storedCode.getExpiration().isBefore(before.plus(Constants.EMAIL_CODE_TTL)));
        assertFalse(storedCode.getExpiration().isAfter(after.plus(Constants.EMAIL_CODE_TTL)));
        assertEquals(messagesBefore + 1, sink.received().size());
        EmailMessage message = sink.received().get(messagesBefore).getPayload();
        assertEquals(EmailMessage.EMAIL, message.notificationType());
        assertEquals(user.getEmail(), message.notificationAddress());
        assertEquals("DV01 verification code", message.subject());
        assertEquals("your email verification code:" + storedCode.getCode(), message.text());
    }

    @Test
    @TestTransaction
    void sendEmailCodeAgainKeepsOneCodeOfUserAndSendsTheNewOne() {
        User user = persistUser("send-again@example.com");
        InMemorySink<EmailMessage> sink = connector.sink("notification-messages");

        verificationService.sendEmailCode(user.getId());
        verificationService.sendEmailCode(user.getId());

        assertEquals(1, emailCodeRepository.count("user", user));
        EmailMessage lastMessage = sink.received().get(sink.received().size() - 1).getPayload();
        assertEquals("your email verification code:" + emailCodeRepository.findByUser(user).getCode(),
                lastMessage.text());
    }

    @Test
    @TestTransaction
    void verifyEmailMarksUserAsVerifiedForCurrentMatchingCode() {
        User user = persistUser("verify-code@example.com");
        persistCode(user, "ABC123", Instant.now().plusSeconds(300));

        assertTrue(verificationService.verifyEmail(user.getId(), "ABC123"));
        assertTrue(userRepository.findById(user.getId()).getIsVerified());
        assertNull(emailCodeRepository.findByUser(user));
    }

    @Test
    @TestTransaction
    void verifyEmailRejectsWrongAndExpiredCodesWithoutVerifyingUser() {
        User wrongCodeUser = persistUser("wrong-code@example.com");
        User expiredCodeUser = persistUser("expired-code@example.com");
        persistCode(wrongCodeUser, "ABC123", Instant.now().plusSeconds(300));
        persistCode(expiredCodeUser, "DEF456", Instant.now().minusSeconds(1));

        assertFalse(verificationService.verifyEmail(wrongCodeUser.getId(), "WRONG1"));
        assertFalse(verificationService.verifyEmail(expiredCodeUser.getId(), "DEF456"));
        assertFalse(userRepository.findById(wrongCodeUser.getId()).getIsVerified());
        assertFalse(userRepository.findById(expiredCodeUser.getId()).getIsVerified());
    }

    @Test
    @TestTransaction
    void missingUserOrCodeThrowsNotFound() {
        User userWithoutCode = persistUser("no-code@example.com");

        assertThrows(EntityNotFoundException.class,
                () -> verificationService.sendEmailCode(UUID.randomUUID()));
        assertThrows(EntityNotFoundException.class,
                () -> verificationService.verifyEmail(UUID.randomUUID(), "ABC123"));
        assertThrows(EntityNotFoundException.class,
                () -> verificationService.verifyEmail(userWithoutCode.getId(), "ABC123"));
    }

    private User persistUser(String email) {
        User user = User.builder()
                .email(email)
                .password("password123")
                .isVerified(false)
                .build();
        userRepository.persistAndFlush(user);
        return user;
    }

    private void persistCode(User user, String value, Instant expiration) {
        emailCodeRepository.persistAndFlush(EmailCode.builder()
                .user(user)
                .code(value)
                .expiration(expiration)
                .build());
    }
}
