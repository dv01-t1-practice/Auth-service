package team.anonyms.stockcalculator.authservice.security.provider;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.IdentityProvider;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.TrustedAuthenticationRequest;
import io.quarkus.security.runtime.QuarkusPrincipal;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.util.UUID;

/**
 * Trusts the user ID the gateway sends: the gateway has checked the session. The role of the user is read from the
 * database on every request, so a changed role takes effect at once.
 */
@RequiredArgsConstructor
@ApplicationScoped
public class TrustedIdentityProvider implements IdentityProvider<TrustedAuthenticationRequest> {
    private final UserService userService;

    public Class<TrustedAuthenticationRequest> getRequestType() {
        return TrustedAuthenticationRequest.class;
    }

    public Uni<SecurityIdentity> authenticate(
            TrustedAuthenticationRequest request,
            AuthenticationRequestContext context
    ) {
        UUID userId;
        try {
            userId = UUID.fromString(request.getPrincipal());
        } catch (IllegalArgumentException e) {
            return Uni.createFrom().failure(new AuthenticationFailedException("Invalid X-User-Id", e));
        }

        // The database is blocking, and authentication runs on an I/O thread
        return context.runBlocking(() -> {
            QuarkusSecurityIdentity.Builder identity = QuarkusSecurityIdentity.builder()
                    .setPrincipal(new QuarkusPrincipal(request.getPrincipal()));
            userService.findRole(userId).ifPresent(role -> identity.addRole(role.name()));

            return identity.build();
        });
    }
}
