package team.anonyms.stockcalculator.authservice.dto.controller.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserToRegisterControllerDto(
        @Email
        @NotBlank
        String email,

        @Size(min = 8)
        @NotBlank
        String password
) {
}
