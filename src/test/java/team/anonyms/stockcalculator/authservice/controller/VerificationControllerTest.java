package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.VerificationService;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class VerificationControllerTest {

    @InjectMock
    VerificationService verificationService;

    @InjectMock
    AuthenticatedUser authenticatedUser;

    @Inject
    VerificationController verificationController;

    @Test
    void sendEmailCodeUsesAuthenticatedUserId() {
        UUID userId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);

        verificationController.sendEmailCode();

        Mockito.verify(verificationService).sendEmailCode(userId);
    }

    @Test
    void verifyEmailReturnsTrueForAcceptedCode() {
        UUID userId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        Mockito.when(verificationService.verifyEmail(userId, "ABC123")).thenReturn(true);

        assertTrue(verificationController.verifyEmail("ABC123"));

        Mockito.verify(verificationService).verifyEmail(userId, "ABC123");
    }

    @Test
    void verifyEmailReturnsFalseForRejectedCode() {
        UUID userId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        Mockito.when(verificationService.verifyEmail(userId, "WRONG1")).thenReturn(false);

        assertFalse(verificationController.verifyEmail("WRONG1"));

        Mockito.verify(verificationService).verifyEmail(userId, "WRONG1");
    }

    @Test
    void verifyEmailPropagatesMissingCode() {
        UUID userId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);
        EntityNotFoundException failure = new EntityNotFoundException("EmailCode is not found");
        Mockito.when(verificationService.verifyEmail(userId, "ABC123")).thenThrow(failure);

        EntityNotFoundException thrown = assertThrows(
                EntityNotFoundException.class,
                () -> verificationController.verifyEmail("ABC123")
        );

        assertSame(failure, thrown);
    }
}
