package team.anonyms.stockcalculator.authservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;
import team.anonyms.stockcalculator.authservice.service.AdminService;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class PublicAuthFlowTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TestHTTPResource("/")
    URL baseUrl;

    @Inject
    UserRepository userRepository;

    @Inject
    AdminService adminService;

    @Test
    void registrationPersistsUserAndDuplicateRequestReturnsConflict() throws Exception {
        String email = "http-" + UUID.randomUUID() + "@example.com";
        String request = credentials(email, "password123");
        allow(email);

        HttpResponse<String> created = post("user", request);

        assertEquals(201, created.statusCode());
        User stored = userRepository.findByEmail(email).orElseThrow();
        assertEquals(User.Role.USER, stored.getRole());
        assertTrue(BcryptUtil.matches("password123", stored.getPassword()));

        HttpResponse<String> duplicate = post("user", request);

        assertEquals(409, duplicate.statusCode());
        JsonNode error = json.readTree(duplicate.body());
        assertTrue(error.get("message").asText().contains(email));
        assertEquals(stored.getId(), userRepository.findByEmail(email).orElseThrow().getId());
    }

    @Test
    void registrationOfEmailThatIsNotAllowedIsForbidden() throws Exception {
        String email = "stranger-" + UUID.randomUUID() + "@example.com";

        HttpResponse<String> response = post("user", credentials(email, "password123"));

        assertEquals(403, response.statusCode());
        JsonNode error = json.readTree(response.body());
        assertTrue(error.get("message").asText().contains(email));
        assertEquals("Ask an administrator to allow the email", error.get("probableSolution").asText());
        assertFalse(userRepository.findByEmail(email).isPresent());
    }

    @Test
    void wrongPasswordAndUnknownEmailDoNotIssueSessionCookie() throws Exception {
        String email = "login-" + UUID.randomUUID() + "@example.com";
        allow(email);
        assertEquals(201, post("user", credentials(email, "password123")).statusCode());

        HttpResponse<String> wrongPassword = post("auth", credentials(email, "wrongpass"));
        HttpResponse<String> missingUser = post("auth", credentials("missing-" + UUID.randomUUID() + "@example.com", "password123"));

        assertEquals(401, wrongPassword.statusCode());
        assertTrue(wrongPassword.headers().firstValue("Set-Cookie").isEmpty());
        assertEquals(404, missingUser.statusCode());
        assertTrue(missingUser.headers().firstValue("Set-Cookie").isEmpty());
        assertTrue(json.readTree(missingUser.body()).get("message").asText().contains("User not found"));
    }

    private void allow(String email) {
        adminService.addAllowedEmail(new AllowedEmailToAddServiceDto(email));
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "api/v1/" + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
