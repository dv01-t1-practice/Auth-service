package team.anonyms.stockcalculator.authservice.security.provider;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.TrustedAuthenticationRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrustedIdentityProviderTest {

    private final TrustedIdentityProvider identityProvider = new TrustedIdentityProvider();
    private final AuthenticationRequestContext context = Mockito.mock(AuthenticationRequestContext.class);

    @Test
    void supportsTrustedAuthenticationRequests() {
        assertSame(TrustedAuthenticationRequest.class, identityProvider.getRequestType());
    }

    @Test
    void returnsIdentityWithRightPrincipalWhenUUIDIsAcceptable() {
        String userId = UUID.randomUUID().toString();
        TrustedAuthenticationRequest request = new TrustedAuthenticationRequest(userId);

        SecurityIdentity identity = identityProvider.authenticate(request, context).await().indefinitely();

        assertEquals(userId, identity.getPrincipal().getName());
        assertFalse(identity.isAnonymous());
    }

    @Test
    void rejectsInvalidUserIds() {
        for (String userId : new String[]{"", "not-a-uuid", " "}) {
            TrustedAuthenticationRequest request = new TrustedAuthenticationRequest(userId);

            AuthenticationFailedException failure = assertThrows(AuthenticationFailedException.class,
                    () -> identityProvider.authenticate(request, context).await().indefinitely(), userId);

            assertEquals("Invalid X-User-Id", failure.getMessage());
            assertInstanceOf(IllegalArgumentException.class, failure.getCause());
        }
    }
}
