package team.anonyms.stockcalculator.authservice.dto.service.user;

import java.util.UUID;

public record UserServiceDto(
        UUID id,
        String email,
        Boolean isVerified
) {
}
