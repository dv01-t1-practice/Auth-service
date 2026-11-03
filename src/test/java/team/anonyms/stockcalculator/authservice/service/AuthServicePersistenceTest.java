package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class AuthServicePersistenceTest {
    @Inject
    AuthService authService;

    @Inject
    UserService userService;

    @InjectSpy
    SessionRepository sessionRepository;

    @Test
    void loginPersistsSessionWithoutCallerTransaction() {
        userService.register(new UserToRegisterServiceDto("login@example.com", "password123"));
        Mockito.doNothing().when(sessionRepository).persistToRedis(Mockito.any(Session.class));

        // No @TestTransaction: the application must manage the login transaction itself.
        UUID sessionId = authService.login(new CredentialsServiceDto(
                "login@example.com", "password123", "test-agent", "127.0.0.1"
        ));

        assertNotNull(sessionId);
        Session stored = sessionRepository.findById(sessionId);
        assertNotNull(stored);
        assertEquals("login@example.com", stored.getUser().getEmail());
        assertEquals("test-agent", stored.getUserAgent());
        assertEquals("127.0.0.1", stored.getUserIpAddress());
        assertNotNull(stored.getCreatedAt());
        ArgumentCaptor<Session> redisSession = ArgumentCaptor.forClass(Session.class);
        Mockito.verify(sessionRepository).persistToRedis(redisSession.capture());
        assertEquals(sessionId, redisSession.getValue().getId());
    }
}
