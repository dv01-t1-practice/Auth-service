package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailToAddControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.mapper.AdminMapper;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.AdminService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@QuarkusComponentTest
class AdminControllerTest {

    @InjectMock
    AdminService adminService;

    @InjectMock
    AdminMapper adminMapper;

    @InjectMock
    AuthenticatedUser authenticatedUser;

    @Inject
    AdminController adminController;

    @Test
    void getAllowedEmailsReturnsMappedEmails() {
        List<AllowedEmailServiceDto> serviceDtos = List.of(
                new AllowedEmailServiceDto(UUID.randomUUID(), "user@mail.com", Instant.now())
        );
        List<AllowedEmailControllerDto> responseDtos = List.of(
                new AllowedEmailControllerDto(serviceDtos.getFirst().id(), "user@mail.com", Instant.now())
        );
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());
        Mockito.when(adminService.getAllowedEmails()).thenReturn(serviceDtos);
        Mockito.when(adminMapper.allowedEmailsServiceToControllerDto(serviceDtos)).thenReturn(responseDtos);

        assertSame(responseDtos, adminController.getAllowedEmails());
    }

    @Test
    void addAllowedEmailMapsRequestAndDelegatesToService() {
        AllowedEmailToAddControllerDto input = new AllowedEmailToAddControllerDto("new@mail.com");
        AllowedEmailToAddServiceDto mapped = new AllowedEmailToAddServiceDto("new@mail.com");
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());
        Mockito.when(adminMapper.allowedEmailToAddControllerToServiceDto(input)).thenReturn(mapped);

        adminController.addAllowedEmail(input);

        Mockito.verify(adminService).addAllowedEmail(mapped);
    }

    @Test
    void addAllowedEmailPropagatesDuplicate() {
        AllowedEmailToAddControllerDto input = new AllowedEmailToAddControllerDto("taken@mail.com");
        AllowedEmailToAddServiceDto mapped = new AllowedEmailToAddServiceDto("taken@mail.com");
        EntityAlreadyExistsException failure = new EntityAlreadyExistsException("Email is already allowed");
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());
        Mockito.when(adminMapper.allowedEmailToAddControllerToServiceDto(input)).thenReturn(mapped);
        Mockito.doThrow(failure).when(adminService).addAllowedEmail(mapped);

        assertSame(failure, assertThrows(
                EntityAlreadyExistsException.class,
                () -> adminController.addAllowedEmail(input)
        ));
    }

    @Test
    void deleteAllowedEmailDelegatesToService() {
        UUID allowedEmailId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());

        adminController.deleteAllowedEmail(allowedEmailId);

        Mockito.verify(adminService).deleteAllowedEmail(allowedEmailId);
    }

    @Test
    void deleteAllowedEmailPropagatesUnknownEmail() {
        UUID allowedEmailId = UUID.randomUUID();
        EntityNotFoundException failure = new EntityNotFoundException("Allowed email is not found");
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());
        Mockito.doThrow(failure).when(adminService).deleteAllowedEmail(allowedEmailId);

        assertEquals(failure, assertThrows(
                EntityNotFoundException.class,
                () -> adminController.deleteAllowedEmail(allowedEmailId)
        ));
    }
}
