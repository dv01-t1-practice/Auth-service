package team.anonyms.stockcalculator.authservice.dto.service.admin;

import java.time.Instant;
import java.util.UUID;

public record AllowedEmailServiceDto(
        UUID id,
        String email,
        Instant createdAt
) {
}
