package team.anonyms.stockcalculator.authservice.dto.controller.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Messages of the constraints follow the name of the field in the error: e.g. "email is required"
 */
public record AllowedEmailToAddControllerDto(
        @NotBlank(message = "is required")
        @Email(message = "must be a valid email, e.g. name@example.com")
        @Size(max = 254, message = "must have at most 254 characters")
        String email
) {
}
