package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EmailNotAllowedException;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    AdminService adminService;

    @Inject
    UserRepository userRepository;

    @InjectSpy
    SessionRepository sessionRepository;

    @Test
    @TestTransaction
    void registerPersistsUserWithUserRoleAndBcryptPassword() {
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto("new@example.com"));

        userService.register(new UserToRegisterServiceDto("new@example.com", "password123"));

        User saved = userRepository.findByEmail("new@example.com").orElseThrow();
        assertEquals(User.Role.USER, saved.getRole());
        assertNotEquals("password123", saved.getPassword());
        assertTrue(BcryptUtil.matches("password123", saved.getPassword()));
        assertEquals(new UserServiceDto(saved.getId(), saved.getEmail(), User.Role.USER),
                userService.me(saved.getId()));
        assertEquals(Optional.of(User.Role.USER), userService.findRole(saved.getId()));
    }

    @Test
    @TestTransaction
    void allowedEmailGivesOneAccountWhoseEmailSignsInInAnyCase() {
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto("Mixed@Example.com"));

        userService.register(new UserToRegisterServiceDto("MIXED@example.com", "password123"));

        assertThrows(EntityAlreadyExistsException.class,
                () -> userService.register(new UserToRegisterServiceDto("mixed@EXAMPLE.com", "password123")));
        assertEquals(1, userRepository.count("email", "mixed@example.com"));
        assertEquals(1, userRepository.count("lower(email)", "mixed@example.com"));
        Mockito.doNothing().when(sessionRepository).persistToRedis(Mockito.any(Session.class));
        assertNotNull(login("Mixed@Example.COM", "password123"));
    }

    @Test
    @TestTransaction
    void registerRejectsEmailThatIsNotAllowed() {
        assertThrows(EmailNotAllowedException.class,
                () -> userService.register(new UserToRegisterServiceDto("stranger@example.com", "password123")));

        assertTrue(userRepository.findByEmail("stranger@example.com").isEmpty());
    }

    @Test
    @TestTransaction
    void roleIsStoredAndReadBack() {
        User admin = User.builder()
                .email("stored-admin@example.com")
                .password("password123")
                .role(User.Role.ADMIN)
                .build();
        userRepository.persistAndFlush(admin);
        userRepository.getEntityManager().clear();

        assertEquals(User.Role.ADMIN, userRepository.findById(admin.getId()).getRole());
        assertEquals(Optional.empty(), userService.findRole(UUID.randomUUID()));
    }

    @Test
    @TestTransaction
    void duplicateEmailAndUnknownUserFailWithoutChangingStoredData() {
        User user = User.builder()
                .email("taken@example.com")
                .password("password123")
                .build();
        userRepository.persistAndFlush(user);
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto("taken@example.com"));

        assertThrows(EntityAlreadyExistsException.class,
                () -> userService.register(new UserToRegisterServiceDto("taken@example.com", "password123")));
        assertThrows(EntityNotFoundException.class,
                () -> userService.me(UUID.randomUUID()));
        assertEquals("taken@example.com", userRepository.findById(user.getId()).getEmail());
    }

    @Test
    void changePasswordReplacesLoginPasswordAndEndsOtherSessions() {
        // No @TestTransaction: the change and the end of the sessions must commit together on their own
        String email = "password-" + UUID.randomUUID() + "@example.com";
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto(email));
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
