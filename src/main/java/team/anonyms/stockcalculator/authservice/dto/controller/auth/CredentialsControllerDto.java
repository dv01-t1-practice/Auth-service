package team.anonyms.stockcalculator.authservice.dto.controller.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Messages of the constraints follow the name of the field in the error: e.g. "password must have at least 8 characters"
 */
public record CredentialsControllerDto(
        @NotBlank(message = "is required")
        @Email(message = "must be a valid email, e.g. name@example.com")
        @Size(max = 254, message = "must have at most 254 characters")
        String email,

        // Without the upper limit of registration: a password is only compared with the stored one
        @NotBlank(message = "is required")
        @Size(min = 8, message = "must have at least 8 characters")
        String password
) {
}
