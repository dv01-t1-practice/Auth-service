package team.anonyms.stockcalculator.authservice.service.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.kafka.client.serialization.ObjectMapperSerializer;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.smallrye.reactive.messaging.memory.InMemorySink;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.spi.Connector;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.service.kafka.EmailMessage;
import team.anonyms.stockcalculator.authservice.service.KafkaProducerService;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class KafkaMessagingTest {
    @Inject
    KafkaProducerService producer;

    @Inject
    @Connector("smallrye-in-memory")
    InMemoryConnector connector;

    @Test
    void sendEmailPublishesMessageToConfiguredChannel() {
        EmailMessage message = new EmailMessage(
                "test@example.com", "Verification", "Code: ABC123"
        );
        InMemorySink<EmailMessage> sink = connector.sink("notification-messages");
        int messagesBefore = sink.received().size();

        producer.sendEmail(message);

        assertEquals(messagesBefore + 1, sink.received().size());
        assertEquals(message, sink.received().get(messagesBefore).getPayload());
    }

    @Test
    void configuredKafkaSerializerProducesExpectedJsonFields() throws Exception {
        EmailMessage message = new EmailMessage(
                "test@example.com", "Verification", "Code: ABC123"
        );
        byte[] bytes = new ObjectMapperSerializer<EmailMessage>()
                .serialize("notification-messages", message);
        JsonNode json = new ObjectMapper().readTree(bytes);

        assertEquals(3, json.size());
        assertEquals(message.email(), json.get("email").asText());
        assertEquals(message.subject(), json.get("subject").asText());
        assertEquals(message.text(), json.get("text").asText());
    }
}
