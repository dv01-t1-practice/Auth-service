package team.anonyms.stockcalculator.authservice.dto.service.user;

public record PasswordChangeServiceDto(
        String currentPassword,
        String newPassword
) {
}
