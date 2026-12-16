package team.anonyms.stockcalculator.authservice.dto.controller.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AllowedEmailToAddControllerDto(
        @Email
        @NotBlank
        String email
) {
}
