package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class AuthServicePersistenceTest {
    @Inject
    AuthService authService;

    @Inject
    UserService userService;

    @Inject
    AdminService adminService;

    @Inject
    UserRepository userRepository;

    @InjectSpy
    SessionRepository sessionRepository;

    @Test
    void loginPersistsSessionWithoutCallerTransaction() {
        register("login@example.com");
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

    @Test
    void logoutDeletesOnlyGivenSessionAndOnlyForItsUser() {
        String email = "logout-" + UUID.randomUUID() + "@example.com";
        UUID userId = register(email);
        stubRedis();
        UUID ended = login(email);
        UUID kept = login(email);

        authService.logout(UUID.randomUUID(), ended);

        assertTrue(exists(ended));
        Mockito.verify(sessionRepository, Mockito.never()).deleteFromRedis(Mockito.any());

        authService.logout(userId, ended);

        assertFalse(exists(ended));
        assertTrue(exists(kept));
        Mockito.verify(sessionRepository).deleteFromRedis(ended);
        Mockito.verify(sessionRepository, Mockito.never()).deleteFromRedis(kept);
    }

    @Test
    void logoutOtherSessionsKeepsGivenSessionAndSessionsOfOtherUsers() {
        String email = "sessions-" + UUID.randomUUID() + "@example.com";
        String otherEmail = "sessions-" + UUID.randomUUID() + "@example.com";
        UUID userId = register(email);
        register(otherEmail);
        stubRedis();
        UUID kept = login(email);
        UUID ended = login(email);
        UUID ofOtherUser = login(otherEmail);

        authService.logoutOtherSessions(userId, kept);

        assertTrue(exists(kept));
        assertFalse(exists(ended));
        assertTrue(exists(ofOtherUser));
        Mockito.verify(sessionRepository).deleteFromRedis(ended);
        Mockito.verify(sessionRepository, Mockito.never()).deleteFromRedis(kept);
        Mockito.verify(sessionRepository, Mockito.never()).deleteFromRedis(ofOtherUser);
    }

    private UUID register(String email) {
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto(email));
        userService.register(new UserToRegisterServiceDto(email, "password123"));
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    private void stubRedis() {
        Mockito.doNothing().when(sessionRepository).persistToRedis(Mockito.any(Session.class));
        Mockito.doNothing().when(sessionRepository).deleteFromRedis(Mockito.any(UUID.class));
    }

    private UUID login(String email) {
        return authService.login(new CredentialsServiceDto(email, "password123", "test-agent", "127.0.0.1"));
    }

    // A query, not findById: findById may return a session the test has loaded before it is deleted
    private boolean exists(UUID sessionId) {
        return sessionRepository.count("id", sessionId) > 0;
    }
}
