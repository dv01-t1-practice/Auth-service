package team.anonyms.stockcalculator.authservice.dto.controller.user;

import team.anonyms.stockcalculator.authservice.entity.User;

import java.util.UUID;

public record UserControllerDto(
        UUID id,
        String email,
        User.Role role
) {
}
