package team.anonyms.stockcalculator.authservice.dto.controller.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Messages of the constraints follow the name of the field in the error: e.g. "newPassword is required"
 */
public record PasswordChangeControllerDto(
        // Its length is not checked: it is only compared with the stored one
        @NotBlank(message = "is required")
        String currentPassword,

        @NotBlank(message = "is required")
        @Size(min = MIN_PASSWORD_LENGTH, max = MAX_PASSWORD_LENGTH, message = "must have {min} to {max} characters")
        String newPassword
) {
    public static final int MIN_PASSWORD_LENGTH = 8;
    /**
     * bcrypt uses only the first 72 bytes of a password, so a longer one adds nothing to its strength
     */
    public static final int MAX_PASSWORD_LENGTH = 128;
}
