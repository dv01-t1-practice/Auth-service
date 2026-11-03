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

import java.util.UUID;

@ApplicationScoped
public class TrustedIdentityProvider implements IdentityProvider<TrustedAuthenticationRequest> {
    public Class<TrustedAuthenticationRequest> getRequestType() {
        return TrustedAuthenticationRequest.class;
    }

    public Uni<SecurityIdentity> authenticate(
            TrustedAuthenticationRequest request,
            AuthenticationRequestContext context
    ) {
        try {
            UUID.fromString(request.getPrincipal());
            } catch (IllegalArgumentException e) {
                return Uni.createFrom().failure(new AuthenticationFailedException("Invalid X-User-Id", e));
            }

            return Uni.createFrom().item(
                    QuarkusSecurityIdentity.builder()
                            .setPrincipal(new QuarkusPrincipal(request.getPrincipal()))
                            .build()
            );
    }
}