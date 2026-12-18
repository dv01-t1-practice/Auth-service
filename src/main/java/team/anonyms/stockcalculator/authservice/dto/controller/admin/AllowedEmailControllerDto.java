package team.anonyms.stockcalculator.authservice.dto.controller.admin;

import java.time.Instant;
import java.util.UUID;

public record AllowedEmailControllerDto(
        UUID id,
        String email,
        Instant createdAt
) {
}
