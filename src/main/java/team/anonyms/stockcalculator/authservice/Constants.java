package team.anonyms.stockcalculator.authservice;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;

@ApplicationScoped
public final class Constants {
    public static final Duration SESSION_TTL = Duration.ofDays(7);
    public static final Duration EMAIL_CODE_TTL = Duration.ofMinutes(15);

    private Constants() {}
}
