package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserToRegisterControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.mapper.UserMapper;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@QuarkusComponentTest
class UserControllerTest {

    @InjectMock
    UserService userService;

    @InjectMock
    UserMapper userMapper;

    @InjectMock
    AuthenticatedUser authenticatedUser;

    @Inject
    UserController userController;

    @Test
    void meReturnsMappedCurrentUser() {
        UUID userId = UUID.randomUUID();
        UserServiceDto serviceDto = new UserServiceDto(userId, "test@mail.com", true);
        UserControllerDto responseDto = new UserControllerDto(userId, "test@mail.com", true);
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        Mockito.when(userService.me(userId)).thenReturn(serviceDto);
        Mockito.when(userMapper.userServiceToControllerDto(serviceDto)).thenReturn(responseDto);

        UserControllerDto result = userController.me();

        assertEquals(responseDto, result);
        Mockito.verify(userService).me(userId);
        Mockito.verify(userMapper).userServiceToControllerDto(serviceDto);
    }

    @Test
    void mePropagatesUnknownUserWithoutMapping() {
        UUID userId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        EntityNotFoundException failure = new EntityNotFoundException("User is not found");
        Mockito.when(userService.me(userId)).thenThrow(failure);

        EntityNotFoundException thrown = assertThrows(
                EntityNotFoundException.class,
                () -> userController.me()
        );

        assertSame(failure, thrown);
        Mockito.verifyNoInteractions(userMapper);
    }

    @Test
    void registerMapsRequestAndDelegatesToService() {
        UserToRegisterControllerDto input = new UserToRegisterControllerDto(
                "test@mail.com", "password123"
        );
        UserToRegisterServiceDto mapped = new UserToRegisterServiceDto(
                input.email(), input.password()
        );
        Mockito.when(userMapper.userToRegisterControllerToServiceDto(input)).thenReturn(mapped);

        userController.register(input);

        Mockito.verify(userService).register(mapped);
    }

    @Test
    void registerPropagatesDuplicateEmail() {
        UserToRegisterControllerDto input = new UserToRegisterControllerDto(
                "taken@mail.com", "password123"
        );
        UserToRegisterServiceDto mapped = new UserToRegisterServiceDto(
                input.email(), input.password()
        );
        Mockito.when(userMapper.userToRegisterControllerToServiceDto(input)).thenReturn(mapped);
        EntityAlreadyExistsException failure = new EntityAlreadyExistsException("Email is taken");
        Mockito.doThrow(failure).when(userService).register(mapped);

        EntityAlreadyExistsException thrown = assertThrows(
                EntityAlreadyExistsException.class,
                () -> userController.register(input)
        );

        assertSame(failure, thrown);
    }

    @Test
    void updateUsesAuthenticatedUserIdAndEmail() {
        UUID userId = UUID.randomUUID();
        String email = "new@mail.com";
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);

        userController.update(email);

        Mockito.verify(userService).update(userId, email);
    }

    @Test
    void updatePropagatesDuplicateEmail() {
        UUID userId = UUID.randomUUID();
        String email = "taken@mail.com";
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        EntityAlreadyExistsException failure = new EntityAlreadyExistsException("Email is taken");
        Mockito.doThrow(failure).when(userService).update(userId, email);

        EntityAlreadyExistsException thrown = assertThrows(
                EntityAlreadyExistsException.class,
                () -> userController.update(email)
        );

        assertSame(failure, thrown);
    }

    @Test
    void changePasswordMapsRequestAndPassesUserAndSession() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        PasswordChangeControllerDto input = new PasswordChangeControllerDto("old-password", "new-password");
        PasswordChangeServiceDto mapped = new PasswordChangeServiceDto(input.currentPassword(), input.newPassword());
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        Mockito.when(userMapper.passwordChangeControllerToServiceDto(input)).thenReturn(mapped);

        userController.changePassword(input, sessionId);

        Mockito.verify(userService).changePassword(userId, sessionId, mapped);
    }

    @Test
    void changePasswordPropagatesWrongCurrentPassword() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        PasswordChangeControllerDto input = new PasswordChangeControllerDto("wrong-password", "new-password");
        PasswordChangeServiceDto mapped = new PasswordChangeServiceDto(input.currentPassword(), input.newPassword());
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        Mockito.when(userMapper.passwordChangeControllerToServiceDto(input)).thenReturn(mapped);
        WrongPasswordException failure = new WrongPasswordException("Current password is wrong");
        Mockito.doThrow(failure).when(userService).changePassword(userId, sessionId, mapped);

        WrongPasswordException thrown = assertThrows(
                WrongPasswordException.class,
                () -> userController.changePassword(input, sessionId)
        );

        assertSame(failure, thrown);
    }
}
