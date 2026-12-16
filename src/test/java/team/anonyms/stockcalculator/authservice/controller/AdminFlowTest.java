package team.anonyms.stockcalculator.authservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The role of a user is read from the database, as the gateway sends only the user ID
 */
@QuarkusTest
class AdminFlowTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TestHTTPResource("/")
    URL baseUrl;

    @Inject
    UserRepository userRepository;

    @Test
    void adminAllowsEmailForRegistrationAndRemovesIt() throws Exception {
        UUID adminId = persistUser(User.Role.ADMIN);
        String email = "allowed-" + UUID.randomUUID() + "@example.com";

        assertEquals(403, register(email).statusCode());
        assertEquals(201, send(adminId, "POST", "admin/allowed-email", "{\"email\":\"" + email.toUpperCase(Locale.ROOT) + "\"}")
                .statusCode());
        assertEquals(409, send(adminId, "POST", "admin/allowed-email", "{\"email\":\"" + email + "\"}")
                .statusCode());

        JsonNode allowedEmail = findAllowedEmail(adminId, email);
        assertTrue(allowedEmail.hasNonNull("id"));
        assertTrue(allowedEmail.hasNonNull("createdAt"));

        assertEquals(201, register(email).statusCode());
        assertEquals(User.Role.USER, userRepository.findByEmail(email).orElseThrow().getRole());

        String path = "admin/allowed-email/" + allowedEmail.get("id").asText();
        assertEquals(204, send(adminId, "DELETE", path, null).statusCode());
        assertEquals(404, send(adminId, "DELETE", path, null).statusCode());
        assertNull(findAllowedEmail(adminId, email));
        // The account stays: removing an email only stops new registrations
        assertTrue(userRepository.findByEmail(email).isPresent());
    }

    @Test
    void userWithoutAdminRoleIsForbidden() throws Exception {
        UUID userId = persistUser(User.Role.USER);

        HttpResponse<String> response = send(userId, "GET", "admin/allowed-email", null);

        assertEquals(403, response.statusCode());
        assertEquals("Endpoint is available only to administrators",
                json.readTree(response.body()).get("message").asText());
        assertEquals("USER", json.readTree(send(userId, "GET", "user", null).body()).get("role").asText());
    }

    private JsonNode findAllowedEmail(UUID adminId, String email) throws Exception {
        HttpResponse<String> response = send(adminId, "GET", "admin/allowed-email", null);
        assertEquals(200, response.statusCode());

        return StreamSupport.stream(json.readTree(response.body()).spliterator(), false)
                .filter(allowedEmail -> email.equals(allowedEmail.get("email").asText()))
                .findFirst()
                .orElse(null);
    }

    private UUID persistUser(User.Role role) {
        User user = User.builder()
                .email(role.name().toLowerCase(Locale.ROOT) + "-" + UUID.randomUUID() + "@example.com")
                .password("password123")
                .role(role)
                .build();
        QuarkusTransaction.requiringNew().run(() -> userRepository.persist(user));
        return user.getId();
    }

    private HttpResponse<String> register(String email) throws Exception {
        return send(null, "POST", "user", "{\"email\":\"" + email + "\",\"password\":\"password123\"}");
    }

    private HttpResponse<String> send(UUID userId, String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "api/v1/" + path))
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (userId != null) {
            builder.header("X-User-Id", userId.toString());
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
