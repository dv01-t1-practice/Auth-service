package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.Constants;
import team.anonyms.stockcalculator.authservice.dto.service.kafka.EmailMessage;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class VerificationServiceTest {

    @InjectMock
    EmailCodeRepository emailCodeRepository;

    @InjectMock
    UserRepository userRepository;

    @InjectMock
    KafkaProducerService kafkaProducerService;

    @Inject
    VerificationService verificationService;

    @Test
    void sendEmailCodePersistsSixCharacterCodeAndSendsItToUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("test@mail.com").isVerified(false).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        Instant beforeSending = Instant.now();
        verificationService.sendEmailCode(userId);
        Instant afterSending = Instant.now();

        ArgumentCaptor<EmailCode> codeCaptor = ArgumentCaptor.forClass(EmailCode.class);
        ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
        Mockito.verify(emailCodeRepository).persist(codeCaptor.capture());
        Mockito.verify(kafkaProducerService).sendEmail(messageCaptor.capture());

        EmailCode savedCode = codeCaptor.getValue();
        EmailMessage message = messageCaptor.getValue();
        assertAll(
                () -> assertSame(user, savedCode.getUser()),
                () -> assertEquals(6, savedCode.getCode().length()),
                () -> assertTrue(savedCode.getCode().matches("[A-Z0-9]{6}")),
                () -> assertFalse(savedCode.getExpiration().isBefore(beforeSending.plus(Constants.EMAIL_CODE_TTL))),
                () -> assertFalse(savedCode.getExpiration().isAfter(afterSending.plus(Constants.EMAIL_CODE_TTL))),
                () -> assertEquals(EmailMessage.EMAIL, message.notificationType()),
                () -> assertEquals(user.getEmail(), message.notificationAddress()),
                () -> assertEquals("DV01 verification code", message.subject()),
                () -> assertTrue(message.text().contains(savedCode.getCode()))
        );
    }

    @Test
    void sendEmailCodeAgainReplacesPreviousCodeOfUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("test@mail.com").isVerified(false).build();
        Instant previousExpiration = Instant.now().plusSeconds(60);
        EmailCode previousCode = EmailCode.builder()
                .user(user)
                .code("OLD123")
                .expiration(previousExpiration)
                .build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(emailCodeRepository.findByUser(user)).thenReturn(previousCode);

        verificationService.sendEmailCode(userId);

        ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
        Mockito.verify(kafkaProducerService).sendEmail(messageCaptor.capture());
        Mockito.verify(emailCodeRepository, Mockito.never()).persist(Mockito.any(EmailCode.class));
        assertAll(
                () -> assertTrue(previousCode.getCode().matches("[A-Z0-9]{6}")),
                () -> assertTrue(previousCode.getExpiration().isAfter(previousExpiration)),
                () -> assertEquals("your email verification code:" + previousCode.getCode(),
                        messageCaptor.getValue().text())
        );
    }

    @Test
    void sendEmailCodeRejectsUnknownUserWithoutPersistingOrSending() {
        UUID userId = UUID.randomUUID();

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> verificationService.sendEmailCode(userId)
        );

        assertEquals("User is not found; id=" + userId, exception.getMessage());
        Mockito.verifyNoInteractions(emailCodeRepository, kafkaProducerService);
    }

    @Test
    void sendEmailCodeDoesNotSendWhenPersistFails() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("test@mail.com").isVerified(false).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        RuntimeException persistenceFailure = new RuntimeException("database unavailable");
        Mockito.doThrow(persistenceFailure).when(emailCodeRepository).persist(Mockito.any(EmailCode.class));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> verificationService.sendEmailCode(userId)
        );

        assertSame(persistenceFailure, exception);
        Mockito.verifyNoInteractions(kafkaProducerService);
    }

    @Test
    void verifyEmailMarksUserVerifiedForMatchingUnexpiredCode() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).isVerified(false).build();
        EmailCode emailCode = EmailCode.builder()
                .user(user)
                .code("ABC123")
                .expiration(Instant.now().plusSeconds(60))
                .build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(emailCodeRepository.findByUser(user)).thenReturn(emailCode);

        assertTrue(verificationService.verifyEmail(userId, "ABC123"));

        assertTrue(user.getIsVerified());
        Mockito.verify(userRepository).persist(Mockito.same(user));
        Mockito.verify(emailCodeRepository).delete(Mockito.same(emailCode));
    }

    @Test
    void verifyEmailRejectsUnknownUserWithoutLookingUpCode() {
        UUID userId = UUID.randomUUID();

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> verificationService.verifyEmail(userId, "ABC123")
        );

        assertEquals("User is not found; id=" + userId, exception.getMessage());
        Mockito.verifyNoInteractions(emailCodeRepository);
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void verifyEmailRejectsMissingCodeWithoutChangingUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).isVerified(false).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> verificationService.verifyEmail(userId, "ABC123")
        );

        assertEquals("EmailCode is not found; code=ABC123", exception.getMessage());
        assertFalse(user.getIsVerified());
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void verifyEmailRejectsWrongCodeWithoutChangingUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).isVerified(false).build();
        EmailCode emailCode = EmailCode.builder()
                .user(user)
                .code("ABC123")
                .expiration(Instant.now().plusSeconds(60))
                .build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(emailCodeRepository.findByUser(user)).thenReturn(emailCode);

        assertFalse(verificationService.verifyEmail(userId, "XYZ789"));

        assertFalse(user.getIsVerified());
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
        Mockito.verify(emailCodeRepository, Mockito.never()).delete(Mockito.any(EmailCode.class));
    }

    @Test
    void verifyEmailRejectsExpiredCodeWithoutChangingUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).isVerified(false).build();
        EmailCode emailCode = EmailCode.builder()
                .user(user)
                .code("ABC123")
                .expiration(Instant.now().minusSeconds(1))
                .build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(emailCodeRepository.findByUser(user)).thenReturn(emailCode);

        boolean verified = verificationService.verifyEmail(userId, "ABC123");

        assertAll(
                () -> assertFalse(verified),
                () -> assertFalse(user.getIsVerified())
        );
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }
}
