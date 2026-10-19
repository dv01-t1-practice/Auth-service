package team.anonyms.dv01.authservice.dto.service.kafka;

public record EmailMessage(
        String email,
        String subject,
        String text
) {
}
