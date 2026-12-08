package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class UserServicePersistenceTest {
    @Inject
    UserService userService;

    @Inject
    AuthService authService;

    @Inject
    UserRepository userRepository;

    @Inject
    EmailCodeRepository emailCodeRepository;

    @InjectSpy
    SessionRepository sessionRepository;

    @Test
    @TestTransaction
    void registerPersistsUnverifiedUserWithBcryptPassword() {
        userService.register(new UserToRegisterServiceDto("new@example.com", "password123"));

        User saved = userRepository.findByEmail("new@example.com").orElseThrow();
        assertFalse(saved.getIsVerified());
        assertNotEquals("password123", saved.getPassword());
        assertTrue(BcryptUtil.matches("password123", saved.getPassword()));
        assertEquals(new UserServiceDto(saved.getId(), saved.getEmail(), false),
                userService.me(saved.getId()));
    }

    @Test
    @TestTransaction
    void updatePersistsNewEmailAndRequiresReverification() {
        User user = User.builder()
                .email("old@example.com")
                .password("password123")
                .isVerified(true)
                .build();
        userRepository.persistAndFlush(user);

        userService.update(user.getId(), "updated@example.com");

        assertTrue(userRepository.findByEmail("old@example.com").isEmpty());
        User updated = userRepository.findByEmail("updated@example.com").orElseThrow();
        assertEquals(user.getId(), updated.getId());
        assertFalse(updated.getIsVerified());
    }

    @Test
    @TestTransaction
    void updateDeletesCodeSentToPreviousEmail() {
        User user = User.builder()
                .email("code-holder@example.com")
                .password("password123")
                .isVerified(false)
                .build();
        userRepository.persistAndFlush(user);
        emailCodeRepository.persistAndFlush(EmailCode.builder()
                .user(user)
                .code("ABC123")
                .expiration(Instant.now().plusSeconds(300))
                .build());

        userService.update(user.getId(), "code-holder-new@example.com");

        assertNull(emailCodeRepository.findByUser(user));
    }

    @Test
    @TestTransaction
    void duplicateEmailAndUnknownUserFailWithoutChangingStoredData() {
        User user = User.builder()
                .email("taken@example.com")
                .password("password123")
                .isVerified(true)
                .build();
        userRepository.persistAndFlush(user);

        assertThrows(EntityAlreadyExistsException.class,
                () -> userService.register(new UserToRegisterServiceDto("taken@example.com", "password123")));
        assertThrows(EntityAlreadyExistsException.class,
                () -> userService.update(user.getId(), "taken@example.com"));
        assertThrows(EntityNotFoundException.class,
                () -> userService.me(UUID.randomUUID()));
        assertThrows(EntityNotFoundException.class,
                () -> userService.update(UUID.randomUUID(), "other@example.com"));
        assertEquals("taken@example.com", userRepository.findById(user.getId()).getEmail());
        assertTrue(userRepository.findById(user.getId()).getIsVerified());
    }

    @Test
    void changePasswordReplacesLoginPasswordAndEndsOtherSessions() {
        // No @TestTransaction: the change and the end of the sessions must commit together on their own
        String email = "password-" + UUID.randomUUID() + "@example.com";
        userService.register(new UserToRegisterServiceDto(email, "old-password"));
        UUID userId = userRepository.findByEmail(email).orElseThrow().getId();
        Mockito.doNothing().when(sessionRepository).persistToRedis(Mockito.any(Session.class));
        Mockito.doNothing().when(sessionRepository).deleteFromRedis(Mockito.any(UUID.class));
        UUID current = login(email, "old-password");
        UUID other = login(email, "old-password");

        assertThrows(WrongPasswordException.class, () -> userService.changePassword(
                userId, current, new PasswordChangeServiceDto("wrong-password", "new-password")
        ));
        assertEquals(1, sessionRepository.count("id", other));

        userService.changePassword(userId, current, new PasswordChangeServiceDto("old-password", "new-password"));

        assertNull(login(email, "old-password"));
        assertNotNull(login(email, "new-password"));
        assertEquals(1, sessionRepository.count("id", current));
        assertEquals(0, sessionRepository.count("id", other));
        Mockito.verify(sessionRepository).deleteFromRedis(other);
        Mockito.verify(sessionRepository, Mockito.never()).deleteFromRedis(current);
    }

    private UUID login(String email, String password) {
        return authService.login(new CredentialsServiceDto(email, password, "test-agent", "127.0.0.1"));
    }
}
