package team.anonyms.dv01.authservice.dto.service.user;

public record UserToRegisterServiceDto(
        String email,
        String password
) {
}
