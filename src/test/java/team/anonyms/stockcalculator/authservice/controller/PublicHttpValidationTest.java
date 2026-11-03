package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.test.InjectMock;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.service.AuthService;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class PublicHttpValidationTest {
    private final HttpClient client = HttpClient.newHttpClient();

    @TestHTTPResource("/")
    URL baseUrl;

    @InjectMock
    AuthService authService;

    @InjectMock
    UserService userService;

    @Test
    void loginRejectsEachInvalidFieldBeforeCallingService() throws Exception {
        for (String body : invalidBodies()) {
            assertEquals(400, post("auth", body).statusCode(), body);
        }

        Mockito.verifyNoInteractions(authService);
    }

    @Test
    void registrationRejectsEachInvalidFieldBeforeCallingService() throws Exception {
        for (String body : invalidBodies()) {
            assertEquals(400, post("user", body).statusCode(), body);
        }

        Mockito.verifyNoInteractions(userService);
    }

    @Test
    void updateEmailRejectsAnonymousRequestBeforeCallingService() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "api/v1/user/email"))
                .header("Content-Type", "text/plain")
                .PUT(HttpRequest.BodyPublishers.ofString("new@example.com"))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(401, response.statusCode());
        Mockito.verifyNoInteractions(userService);
    }

    private static List<String> invalidBodies() {
        return List.of(
                "{\"password\":\"password123\"}",
                "{\"email\":null,\"password\":\"password123\"}",
                "{\"email\":\"\",\"password\":\"password123\"}",
                "{\"email\":\"not-an-email\",\"password\":\"password123\"}",
                "{\"email\":\"test@example.com\"}",
                "{\"email\":\"test@example.com\",\"password\":null}",
                "{\"email\":\"test@example.com\",\"password\":\"\"}",
                "{\"email\":\"test@example.com\",\"password\":\"1234567\"}"
        );
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "api/v1/" + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
