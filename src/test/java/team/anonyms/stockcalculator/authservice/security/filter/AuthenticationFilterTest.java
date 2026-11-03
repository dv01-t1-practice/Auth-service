package team.anonyms.stockcalculator.authservice.security.filter;

import io.quarkus.security.identity.IdentityProviderManager;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.TrustedAuthenticationRequest;
import io.smallrye.mutiny.Uni;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.ext.web.RoutingContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class AuthenticationFilterTest {

    private final AuthenticationFilter filter = new AuthenticationFilter();

    @Test
    void returnsNoIdentityWhenUserIdHeaderIsMissing() {
        RoutingContext context = Mockito.mock(RoutingContext.class);
        HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
        IdentityProviderManager identityProviderManager = Mockito.mock(IdentityProviderManager.class);
        Mockito.when(context.request()).thenReturn(request);

        SecurityIdentity result = filter.authenticate(
                context, identityProviderManager
        ).await().indefinitely();

        assertNull(result);
        Mockito.verifyNoInteractions(identityProviderManager);
    }

    @Test
    void authenticatesUserIdFromHeader() {
        String userId = UUID.randomUUID().toString();
        RoutingContext context = Mockito.mock(RoutingContext.class);
        HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
        IdentityProviderManager identityProviderManager = Mockito.mock(IdentityProviderManager.class);
        SecurityIdentity expectedIdentity = Mockito.mock(SecurityIdentity.class);
        Mockito.when(context.request()).thenReturn(request);
        Mockito.when(request.getHeader("X-User-Id")).thenReturn(userId);
        Mockito.when(identityProviderManager.authenticate(
                Mockito.any(TrustedAuthenticationRequest.class)
        )).thenReturn(Uni.createFrom().item(expectedIdentity));

        SecurityIdentity result = filter.authenticate(
                context, identityProviderManager
        ).await().indefinitely();

        assertSame(expectedIdentity, result);
        ArgumentCaptor<TrustedAuthenticationRequest> requestCaptor =
                ArgumentCaptor.forClass(TrustedAuthenticationRequest.class);
        Mockito.verify(identityProviderManager).authenticate(requestCaptor.capture());
        assertEquals(userId, requestCaptor.getValue().getPrincipal());
    }

    @Test
    void challengesUnauthenticatedRequestsWithUnauthorized() {
        RoutingContext context = Mockito.mock(RoutingContext.class);

        assertEquals(401, filter.getChallenge(context).await().indefinitely().status);
    }
}
