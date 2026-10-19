package team.anonyms.dv01.authservice.dto.service.user;

import java.util.UUID;

public record UserServiceDto(
        UUID id,
        String email,
        Boolean isVerified
) {
}
