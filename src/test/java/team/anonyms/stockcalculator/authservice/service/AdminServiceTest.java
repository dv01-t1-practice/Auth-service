package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.repository.AllowedEmailRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class AdminServiceTest {

    @InjectMock
    AllowedEmailRepository allowedEmailRepository;

    @Inject
    AdminService adminService;

    @Test
    void getAllowedEmailsReturnsStoredEmailsInRepositoryOrder() {
        AllowedEmail latest = allowedEmail("latest@mail.com", Instant.parse("2026-12-16T10:00:00Z"));
        AllowedEmail earliest = allowedEmail("earliest@mail.com", Instant.parse("2026-12-15T10:00:00Z"));
        Mockito.when(allowedEmailRepository.listLatestFirst()).thenReturn(List.of(latest, earliest));

        List<AllowedEmailServiceDto> result = adminService.getAllowedEmails();

        assertEquals(List.of(
                new AllowedEmailServiceDto(latest.getId(), "latest@mail.com", latest.getCreatedAt()),
                new AllowedEmailServiceDto(earliest.getId(), "earliest@mail.com", earliest.getCreatedAt())
        ), result);
    }

    @Test
    void addAllowedEmailStoresNormalizedEmail() {
        Mockito.when(allowedEmailRepository.findByEmail("new@mail.com")).thenReturn(Optional.empty());

        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto("  New@Mail.COM "));

        ArgumentCaptor<AllowedEmail> captor = ArgumentCaptor.forClass(AllowedEmail.class);
        Mockito.verify(allowedEmailRepository).persist(captor.capture());
        assertEquals("new@mail.com", captor.getValue().getEmail());
        assertNotNull(captor.getValue().getCreatedAt());
    }

    @Test
    void addAllowedEmailRejectsEmailAllowedInAnotherCase() {
        Mockito.when(allowedEmailRepository.findByEmail("taken@mail.com"))
                .thenReturn(Optional.of(allowedEmail("taken@mail.com", Instant.now())));

        EntityAlreadyExistsException exception = assertThrows(
                EntityAlreadyExistsException.class,
                () -> adminService.addAllowedEmail(new AllowedEmailToAddServiceDto("Taken@Mail.com"))
        );

        assertTrue(exception.getMessage().contains("taken@mail.com"));
        Mockito.verify(allowedEmailRepository, Mockito.never()).persist(Mockito.any(AllowedEmail.class));
    }

    @Test
    void deleteAllowedEmailDeletesById() {
        UUID allowedEmailId = UUID.randomUUID();
        Mockito.when(allowedEmailRepository.deleteById(allowedEmailId)).thenReturn(true);

        adminService.deleteAllowedEmail(allowedEmailId);

        Mockito.verify(allowedEmailRepository).deleteById(allowedEmailId);
    }

    @Test
    void deleteAllowedEmailRejectsUnknownId() {
        UUID allowedEmailId = UUID.randomUUID();

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> adminService.deleteAllowedEmail(allowedEmailId)
        );

        assertTrue(exception.getMessage().contains(allowedEmailId.toString()));
    }

    private static AllowedEmail allowedEmail(String email, Instant createdAt) {
        return AllowedEmail.builder().id(UUID.randomUUID()).email(email).createdAt(createdAt).build();
    }
}
