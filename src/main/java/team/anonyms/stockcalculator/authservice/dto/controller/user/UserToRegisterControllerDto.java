package team.anonyms.stockcalculator.authservice.dto.controller.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto.MAX_PASSWORD_LENGTH;
import static team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto.MIN_PASSWORD_LENGTH;

/**
 * Messages of the constraints follow the name of the field in the error: e.g. "email is required"
 */
public record UserToRegisterControllerDto(
        @NotBlank(message = "is required")
        @Email(message = "must be a valid email, e.g. name@example.com")
        @Size(max = 254, message = "must have at most 254 characters")
        String email,

        @NotBlank(message = "is required")
        @Size(min = MIN_PASSWORD_LENGTH, max = MAX_PASSWORD_LENGTH, message = "must have {min} to {max} characters")
        String password
) {
}
