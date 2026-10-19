package team.anonyms.dv01.authservice.dto.service.auth;

public record CredentialsServiceDto(
        String email,
        String password,
        String userAgent,
        String userIpAddress
) {
}
