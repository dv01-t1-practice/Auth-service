package team.anonyms.stockcalculator.authservice.dto.service.user;

public record UserToRegisterServiceDto(
        String email,
        String password
) {
}
