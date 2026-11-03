package team.anonyms.stockcalculator.authservice.dto.controller.user;

import java.util.UUID;

public record UserControllerDto(
        UUID id,
        String email,
        Boolean isVerified
) {
}
