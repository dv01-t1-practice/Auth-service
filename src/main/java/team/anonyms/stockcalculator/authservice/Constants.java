package team.anonyms.stockcalculator.authservice;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;

@ApplicationScoped
public final class Constants {
    public static final Duration SESSION_TTL = Duration.ofDays(7);
    public static final Duration EMAIL_CODE_TTL = Duration.ofMinutes(15);

    /**
     * The gateway sends the ID of the session of a request in this header, as it sends the ID of its user in X-User-Id
     */
    public static final String SESSION_ID_HEADER = "X-Session-Id";

    private Constants() {}
}
