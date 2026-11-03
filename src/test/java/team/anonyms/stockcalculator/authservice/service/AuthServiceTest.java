package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class AuthServiceTest {

    @InjectMock
    SessionRepository sessionRepository;

    @InjectMock
    UserRepository userRepository;

    @Inject
    AuthService authService;

    @Test
    void loginCreatesSessionForValidCredentials() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        String password = "correct-password";
        User user = User.builder()
                .id(userId)
                .email("test@mail.com")
                .password(BcryptUtil.bcryptHash(password))
                .build();
        CredentialsServiceDto credentials = new CredentialsServiceDto(
                user.getEmail(), password, "test-agent", "127.0.0.1"
        );
        Mockito.when(userRepository.findByEmail(credentials.email())).thenReturn(Optional.of(user));
        Mockito.doAnswer(invocation -> {
            Session session = invocation.getArgument(0);
            session.setId(sessionId);
            return null;
        }).when(sessionRepository).persist(Mockito.any(Session.class));

        Instant beforeLogin = Instant.now();
        UUID result = authService.login(credentials);
        Instant afterLogin = Instant.now();

        assertEquals(sessionId, result);
        ArgumentCaptor<Session> sessionCaptor = ArgumentCaptor.forClass(Session.class);
        Mockito.verify(sessionRepository).persist(sessionCaptor.capture());
        Session savedSession = sessionCaptor.getValue();
        assertSame(user, savedSession.getUser());
        assertEquals(credentials.userAgent(), savedSession.getUserAgent());
        assertEquals(credentials.userIpAddress(), savedSession.getUserIpAddress());
        assertNotNull(savedSession.getCreatedAt());
        assertFalse(savedSession.getCreatedAt().isBefore(beforeLogin));
        assertFalse(savedSession.getCreatedAt().isAfter(afterLogin));
        Mockito.verify(sessionRepository).persistToRedis(Mockito.same(savedSession));
    }

    @Test
    void loginReturnsNullForWrongPasswordWithoutCreatingSession() {
        String password = "correct-password";
        User user = User.builder()
                .email("test@mail.com")
                .password(BcryptUtil.bcryptHash(password))
                .build();
        CredentialsServiceDto credentials = new CredentialsServiceDto(
                user.getEmail(), "wrong-password", "test-agent", "127.0.0.1"
        );
        Mockito.when(userRepository.findByEmail(credentials.email())).thenReturn(Optional.of(user));

        assertNull(authService.login(credentials));

        Mockito.verifyNoInteractions(sessionRepository);
    }

    @Test
    void loginRejectsUnknownEmailWithoutCreatingSession() {
        CredentialsServiceDto credentials = new CredentialsServiceDto(
                "missing@mail.com", "password123", "test-agent", "127.0.0.1"
        );
        Mockito.when(userRepository.findByEmail(credentials.email())).thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> authService.login(credentials)
        );

        assertTrue(exception.getMessage().contains(credentials.email()));
        Mockito.verifyNoInteractions(sessionRepository);
    }
}
