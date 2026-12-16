package team.anonyms.stockcalculator.authservice.dto.service.user;

import team.anonyms.stockcalculator.authservice.entity.User;

import java.util.UUID;

public record UserServiceDto(
        UUID id,
        String email,
        User.Role role
) {
}
