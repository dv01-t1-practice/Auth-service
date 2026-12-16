package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EmailNotAllowedException;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.repository.AllowedEmailRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class UserServiceTest {

    @InjectMock
    UserRepository userRepository;

    @InjectMock
    AllowedEmailRepository allowedEmailRepository;

    @InjectMock
    AuthService authService;

    @Inject
    UserService userService;

    @Test
    void registerPersistsUserWithHashedPasswordAndUserRole() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("test@mail.com", "azaza123");
        allow("test@mail.com");
        Mockito.when(userRepository.findByEmail(dto.email())).thenReturn(Optional.empty());

        userService.register(dto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        Mockito.verify(userRepository).persist(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals(dto.email(), savedUser.getEmail());
        assertTrue(BcryptUtil.matches(dto.password(), savedUser.getPassword()));
        assertEquals(User.Role.USER, savedUser.getRole());
    }

    @Test
    void registerStoresEmailAsItIsAllowedRegardlessOfCase() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("Test@Mail.com", "azaza123");
        allow("test@mail.com");
        Mockito.when(userRepository.findByEmail("test@mail.com")).thenReturn(Optional.empty());

        userService.register(dto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        Mockito.verify(userRepository).persist(userCaptor.capture());
        assertEquals("test@mail.com", userCaptor.getValue().getEmail());
    }

    @Test
    void registerRejectsEmailThatIsNotAllowedWithoutPersisting() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("stranger@mail.com", "azaza123");

        EmailNotAllowedException exception = assertThrows(
                EmailNotAllowedException.class,
                () -> userService.register(dto)
        );

        assertTrue(exception.getMessage().contains(dto.email()));
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void registerRejectsExistingEmailInAnyCaseWithoutPersisting() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("TEST@mail.com", "azaza123");
        allow("test@mail.com");
        Mockito.when(userRepository.findByEmail("test@mail.com")).thenReturn(Optional.of(User.builder().build()));

        EntityAlreadyExistsException exception = assertThrows(
                EntityAlreadyExistsException.class,
                () -> userService.register(dto)
        );

        assertTrue(exception.getMessage().contains("test@mail.com"));
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void meReturnsUserDetails() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("test@mail.com").role(User.Role.ADMIN).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        UserServiceDto result = userService.me(userId);

        assertEquals(new UserServiceDto(userId, "test@mail.com", User.Role.ADMIN), result);
    }

    @Test
    void meRejectsUnknownUser() {
        UUID userId = UUID.randomUUID();

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> userService.me(userId)
        );

        assertTrue(exception.getMessage().contains(userId.toString()));
    }

    @Test
    void findRoleReturnsRoleOfUserOrEmptyForUnknownUser() {
        UUID adminId = UUID.randomUUID();
        Mockito.when(userRepository.findById(adminId))
                .thenReturn(User.builder().id(adminId).role(User.Role.ADMIN).build());

        assertEquals(Optional.of(User.Role.ADMIN), userService.findRole(adminId));
        assertEquals(Optional.empty(), userService.findRole(UUID.randomUUID()));
    }

    @Test
    void changePasswordStoresNewHashAndEndsOtherSessions() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        User user = User.builder().id(userId).password(BcryptUtil.bcryptHash("old-password")).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        userService.changePassword(userId, sessionId, new PasswordChangeServiceDto("old-password", "new-password"));

        assertTrue(BcryptUtil.matches("new-password", user.getPassword()));
        assertFalse(BcryptUtil.matches("old-password", user.getPassword()));
        Mockito.verify(userRepository).persist(Mockito.same(user));
        Mockito.verify(authService).logoutOtherSessions(userId, sessionId);
    }

    @Test
    void changePasswordRejectsWrongCurrentPasswordWithoutChangingUser() {
        UUID userId = UUID.randomUUID();
        String oldHash = BcryptUtil.bcryptHash("old-password");
        User user = User.builder().id(userId).password(oldHash).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        WrongPasswordException exception = assertThrows(
                WrongPasswordException.class,
                () -> userService.changePassword(
                        userId, UUID.randomUUID(), new PasswordChangeServiceDto("wrong-password", "new-password")
                )
        );

        assertTrue(exception.getMessage().contains(userId.toString()));
        assertEquals(oldHash, user.getPassword());
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
        Mockito.verifyNoInteractions(authService);
    }

    @Test
    void changePasswordRejectsUnknownUser() {
        UUID userId = UUID.randomUUID();

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> userService.changePassword(
                        userId, UUID.randomUUID(), new PasswordChangeServiceDto("old-password", "new-password")
                )
        );

        assertTrue(exception.getMessage().contains(userId.toString()));
        Mockito.verifyNoInteractions(authService);
    }

    private void allow(String email) {
        Mockito.when(allowedEmailRepository.findByEmail(email)).thenReturn(Optional.of(
                AllowedEmail.builder().id(UUID.randomUUID()).email(email).createdAt(Instant.now()).build()
        ));
    }
}
