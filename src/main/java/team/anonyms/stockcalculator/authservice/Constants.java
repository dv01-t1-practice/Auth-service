package team.anonyms.stockcalculator.authservice;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;

@ApplicationScoped
public final class Constants {
    public static final Duration SESSION_TTL = Duration.ofDays(7);

    /**
     * Security role of {@link team.anonyms.stockcalculator.authservice.entity.User.Role#ADMIN}: annotations take only
     * constants
     */
    public static final String ADMIN_ROLE = "ADMIN";

    /**
     * The gateway sends the ID of the session of a request in this header, as it sends the ID of its user in X-User-Id
     */
    public static final String SESSION_ID_HEADER = "X-Session-Id";

    private Constants() {}
}
