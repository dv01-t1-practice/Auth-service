package team.anonyms.dv01.authservice.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import team.anonyms.dv01.authservice.dto.service.kafka.EmailMessage;

@ApplicationScoped
public class KafkaProducerService {
    @Inject
    @Channel("notification-messages")
    private Emitter<EmailMessage> emailMessageEmitter;

    public void sendEmail(EmailMessage emailMessage) {
        emailMessageEmitter.send(emailMessage);
    }
}
