package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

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
    EmailCodeRepository emailCodeRepository;

    @Inject
    UserService userService;

    @Test
    void registerPersistsUserWithHashedPasswordAndUnverifiedEmail() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("test@mail.com", "azaza123");
        Mockito.when(userRepository.findByEmail(dto.email())).thenReturn(Optional.empty());

        userService.register(dto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        Mockito.verify(userRepository).persist(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals(dto.email(), savedUser.getEmail());
        assertTrue(BcryptUtil.matches(dto.password(), savedUser.getPassword()));
        assertFalse(savedUser.getIsVerified());
    }

    @Test
    void registerRejectsExistingEmailWithoutPersisting() {
        UserToRegisterServiceDto dto = new UserToRegisterServiceDto("test@mail.com", "azaza123");
        Mockito.when(userRepository.findByEmail(dto.email())).thenReturn(Optional.of(User.builder().build()));

        EntityAlreadyExistsException exception = assertThrows(
                EntityAlreadyExistsException.class,
                () -> userService.register(dto)
        );

        assertTrue(exception.getMessage().contains(dto.email()));
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void meReturnsUserDetails() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("test@mail.com").isVerified(true).build();
        Mockito.when(userRepository.findById(userId)).thenReturn(user);

        UserServiceDto result = userService.me(userId);

        assertEquals(new UserServiceDto(userId, "test@mail.com", true), result);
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
    void updateChangesEmailAndResetsVerification() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("old@mail.com").isVerified(true).build();
        String newEmail = "new@mail.com";
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(userRepository.findByEmail(newEmail)).thenReturn(Optional.empty());

        userService.update(userId, newEmail);

        assertEquals(newEmail, user.getEmail());
        assertFalse(user.getIsVerified());
        Mockito.verify(userRepository).persist(Mockito.same(user));
        Mockito.verify(emailCodeRepository).delete("user", user);
    }

    @Test
    void updateRejectsUnknownUserWithoutPersisting() {
        UUID userId = UUID.randomUUID();

        assertThrows(EntityNotFoundException.class, () -> userService.update(userId, "new@mail.com"));

        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }

    @Test
    void updateRejectsTakenEmailWithoutChangingUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("old@mail.com").isVerified(true).build();
        String takenEmail = "taken@mail.com";
        Mockito.when(userRepository.findById(userId)).thenReturn(user);
        Mockito.when(userRepository.findByEmail(takenEmail)).thenReturn(Optional.of(User.builder().build()));

        EntityAlreadyExistsException exception = assertThrows(
                EntityAlreadyExistsException.class,
                () -> userService.update(userId, takenEmail)
        );

        assertTrue(exception.getMessage().contains(takenEmail));
        assertEquals("old@mail.com", user.getEmail());
        assertTrue(user.getIsVerified());
        Mockito.verify(userRepository, Mockito.never()).persist(Mockito.any(User.class));
    }
}
