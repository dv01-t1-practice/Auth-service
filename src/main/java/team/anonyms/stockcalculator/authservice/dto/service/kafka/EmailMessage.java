package team.anonyms.stockcalculator.authservice.dto.service.kafka;

import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * Message of the notification service contract: it consumes such messages from
 * {@code notification.messages.requested} and sends them to {@code notificationAddress}.
 * <p>
 * It is serialized by {@code ObjectMapperSerializer}, which Quarkus does not register types for: without
 * {@link RegisterForReflection} the native image cannot serialize it.
 *
 * @param notificationType always EMAIL
 * @param notificationAddress email address of the user
 */
@RegisterForReflection
public record EmailMessage(
        String notificationType,
        String notificationAddress,
        String subject,
        String text
) {
    public static final String EMAIL = "EMAIL";

    public EmailMessage(String email, String subject, String text) {
        this(EMAIL, email, subject, text);
    }
}
