package team.anonyms.stockcalculator.authservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Email an administrator has allowed to register with
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@Entity
@Table(name = "allowed_emails")
public class AllowedEmail {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Normalized, see {@link #normalize(String)}
     */
    @NotBlank
    @Email
    private String email;

    @NotNull
    private Instant createdAt;

    /**
     * Emails are allowed, registered and signed in with regardless of case: {@code User@Mail.com} is the same address
     * as {@code user@mail.com}. Emails of users are normalized as well
     */
    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
