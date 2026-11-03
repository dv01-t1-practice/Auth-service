package team.anonyms.stockcalculator.authservice.service.kafka;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.kafka.EmailMessage;
import team.anonyms.stockcalculator.authservice.service.KafkaProducerService;

@QuarkusComponentTest
class KafkaProducerServiceTest {

    @InjectMock
    @Channel("notification-messages")
    Emitter<EmailMessage> emailMessageEmitter;

    @Inject
    KafkaProducerService kafkaProducerService;

    @Test
    void sendEmailForwardsMessageToEmitterOnce() {
        EmailMessage message = new EmailMessage(
                "test@mail.com",
                "DV01 verification code",
                "your email verification code:ABC123"
        );

        kafkaProducerService.sendEmail(message);

        Mockito.verify(emailMessageEmitter).send(Mockito.same(message));
        Mockito.verifyNoMoreInteractions(emailMessageEmitter);
    }
}
