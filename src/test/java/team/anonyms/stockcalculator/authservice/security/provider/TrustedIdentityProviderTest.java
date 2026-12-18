package team.anonyms.stockcalculator.authservice.security.provider;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.TrustedAuthenticationRequest;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrustedIdentityProviderTest {

    private final UserService userService = Mockito.mock(UserService.class);
    private final TrustedIdentityProvider identityProvider = new TrustedIdentityProvider(userService);
    private final AuthenticationRequestContext context = Mockito.mock(AuthenticationRequestContext.class);

    @BeforeEach
    void runBlockingWorkInPlace() {
        Mockito.when(context.runBlocking(Mockito.any())).thenAnswer(invocation ->
                Uni.createFrom().item(invocation.<Supplier<SecurityIdentity>>getArgument(0).get())
        );
    }

    @Test
    void supportsTrustedAuthenticationRequests() {
        assertSame(TrustedAuthenticationRequest.class, identityProvider.getRequestType());
    }

    @Test
    void returnsIdentityWithRightPrincipalAndRoleOfUser() {
        UUID userId = UUID.randomUUID();
        Mockito.when(userService.findRole(userId)).thenReturn(Optional.of(User.Role.ADMIN));

        SecurityIdentity identity = authenticate(userId.toString());

        assertEquals(userId.toString(), identity.getPrincipal().getName());
        assertFalse(identity.isAnonymous());
        assertEquals(Set.of("ADMIN"), identity.getRoles());
    }

    @Test
    void returnsIdentityWithoutRolesForUnknownUser() {
        UUID userId = UUID.randomUUID();
        Mockito.when(userService.findRole(userId)).thenReturn(Optional.empty());

        SecurityIdentity identity = authenticate(userId.toString());

        assertEquals(userId.toString(), identity.getPrincipal().getName());
        assertTrue(identity.getRoles().isEmpty());
    }

    @Test
    void rejectsInvalidUserIds() {
        for (String userId : new String[]{"", "not-a-uuid", " "}) {
            AuthenticationFailedException failure = assertThrows(
                    AuthenticationFailedException.class,
                    () -> authenticate(userId),
                    userId
            );

            assertEquals("Invalid X-User-Id", failure.getMessage());
            assertInstanceOf(IllegalArgumentException.class, failure.getCause());
        }

        Mockito.verifyNoInteractions(userService);
    }

    private SecurityIdentity authenticate(String userId) {
        return identityProvider.authenticate(new TrustedAuthenticationRequest(userId), context).await().indefinitely();
    }
}
