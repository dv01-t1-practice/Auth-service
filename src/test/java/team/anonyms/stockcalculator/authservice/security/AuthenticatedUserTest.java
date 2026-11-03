package team.anonyms.stockcalculator.authservice.security;

import io.quarkus.security.identity.SecurityIdentity;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthenticatedUserTest {

    @Test
    void readsUuidFromAuthenticatedPrincipal() {
        UUID expectedId = UUID.randomUUID();
        SecurityIdentity identity = Mockito.mock(SecurityIdentity.class);
        Mockito.when(identity.getPrincipal()).thenReturn(() -> expectedId.toString());

        assertEquals(expectedId, new AuthenticatedUser(identity).getId());
    }

    @Test
    void rejectsPrincipalThatIsNotUuid() {
        SecurityIdentity identity = Mockito.mock(SecurityIdentity.class);
        Mockito.when(identity.getPrincipal()).thenReturn(() -> "not-a-uuid");

        assertThrows(IllegalArgumentException.class,
                () -> new AuthenticatedUser(identity).getId());
    }
}
