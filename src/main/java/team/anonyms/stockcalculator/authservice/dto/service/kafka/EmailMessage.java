package team.anonyms.stockcalculator.authservice.dto.service.kafka;

public record EmailMessage(
        String email,
        String subject,
        String text
) {
}
