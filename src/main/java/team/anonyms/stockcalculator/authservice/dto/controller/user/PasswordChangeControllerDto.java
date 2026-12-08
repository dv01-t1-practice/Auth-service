package team.anonyms.stockcalculator.authservice.dto.controller.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeControllerDto(
        @NotBlank
        String currentPassword,

        @Size(min = 8)
        @NotBlank
        String newPassword
) {
}
