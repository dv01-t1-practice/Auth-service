package team.anonyms.stockcalculator.authservice.security;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.RequestScoped;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@RequestScoped
public class AuthenticatedUser {
    private final SecurityIdentity securityIdentity;

    public UUID getId() {
        return UUID.fromString(securityIdentity.getPrincipal().getName());
    }
}
