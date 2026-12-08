package team.anonyms.stockcalculator.authservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.InjectMock;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.service.AuthService;
import team.anonyms.stockcalculator.authservice.service.UserService;
import team.anonyms.stockcalculator.authservice.service.VerificationService;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@QuarkusTest
class HttpContractTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TestHTTPResource("/")
    URL baseUrl;

    @InjectMock
    AuthService authService;

    @InjectMock
    UserService userService;

    @InjectMock
    VerificationService verificationService;

    @BeforeEach
    void resetMocks() {
        Mockito.reset(authService, userService, verificationService);
    }

    @Test
    void loginReturnsSessionCookieAndMapsRequestMetadata() throws Exception {
        UUID sessionId = UUID.randomUUID();
        Mockito.when(authService.login(any())).thenReturn(sessionId);

        HttpResponse<String> response = post("auth", "{\"email\":\"user@example.com\",\"password\":\"password123\"}");

        assertEquals(200, response.statusCode());
        String cookie = response.headers().firstValue("Set-Cookie").orElseThrow();
        assertTrue(cookie.contains("session=" + sessionId));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("Secure"));
        assertTrue(cookie.contains("SameSite=Strict"));
        ArgumentCaptor<CredentialsServiceDto> credentials = ArgumentCaptor.forClass(CredentialsServiceDto.class);
        Mockito.verify(authService).login(credentials.capture());
        assertEquals("user@example.com", credentials.getValue().email());
        assertEquals("password123", credentials.getValue().password());
        assertEquals("AuthServiceTest", credentials.getValue().userAgent());
        assertFalse(credentials.getValue().userIpAddress().isBlank());
    }

    @Test
    void loginRejectsWrongPasswordWithoutCookie() throws Exception {
        HttpResponse<String> response = post("auth", "{\"email\":\"user@example.com\",\"password\":\"wrongpass\"}");

        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("Set-Cookie").isEmpty());
        Mockito.verify(authService).login(any());
    }

    @Test
    void loginRejectsInvalidBodyBeforeCallingService() throws Exception {
        HttpResponse<String> response = post("auth", "{\"email\":\"invalid\",\"password\":\"short\"}");

        assertEquals(400, response.statusCode());
        Mockito.verifyNoInteractions(authService);
    }

    @Test
    void unknownLoginUserUsesNotFoundExceptionMapper() throws Exception {
        Mockito.when(authService.login(any())).thenThrow(new EntityNotFoundException("User not found"));

        HttpResponse<String> response = post("auth", "{\"email\":\"missing@example.com\",\"password\":\"password123\"}");

        assertEquals(404, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals("User not found", body.get("message").asText());
        assertEquals("An entity you are trying to find either never existed or just deleted", body.get("probableSolution").asText());
    }

    @Test
    void registerReturnsCreatedAndPassesMappedCredentials() throws Exception {
        HttpResponse<String> response = post("user", "{\"email\":\"new@example.com\",\"password\":\"password123\"}");

        assertEquals(201, response.statusCode());
        Mockito.verify(userService).register(new UserToRegisterServiceDto("new@example.com", "password123"));
    }

    @Test
    void registerRejectsInvalidBodyBeforeCallingService() throws Exception {
        HttpResponse<String> response = post("user", "{\"email\":\"invalid\",\"password\":\"short\"}");

        assertEquals(400, response.statusCode());
        Mockito.verifyNoInteractions(userService);
    }

    @Test
    void duplicateRegistrationUsesConflictExceptionMapper() throws Exception {
        Mockito.doThrow(new EntityAlreadyExistsException("Email is taken"))
                .when(userService).register(any());

        HttpResponse<String> response = post("user", "{\"email\":\"taken@example.com\",\"password\":\"password123\"}");

        assertEquals(409, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals("Email is taken", body.get("message").asText());
        assertEquals("Change a value of the field which invokes the conflict", body.get("probableSolution").asText());
    }

    @Test
    void meRequiresAuthenticatedIdentity() throws Exception {
        HttpResponse<String> response = get("user", null);

        assertEquals(401, response.statusCode());
        Mockito.verifyNoInteractions(userService);
    }

    @Test
    void meReturnsCurrentUserForTrustedId() throws Exception {
        UUID userId = UUID.randomUUID();
        Mockito.when(userService.me(userId)).thenReturn(new UserServiceDto(userId, "user@example.com", true));

        HttpResponse<String> response = get("user", userId);

        assertEquals(200, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals(userId.toString(), body.get("id").asText());
        assertEquals("user@example.com", body.get("email").asText());
        assertTrue(body.get("isVerified").asBoolean());
        Mockito.verify(userService).me(userId);
    }

    @Test
    void updateEmailPassesAuthenticatedUserIdAndRawBody() throws Exception {
        UUID userId = UUID.randomUUID();
        HttpRequest request = request("user/email")
                .header("X-User-Id", userId.toString())
                .header("Content-Type", "text/plain")
                .PUT(HttpRequest.BodyPublishers.ofString("new@example.com"))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        Mockito.verify(userService).update(userId, "new@example.com");
    }

    @Test
    void verificationRoutesUseAuthenticatedUserIdAndReturnBoolean() throws Exception {
        UUID userId = UUID.randomUUID();
        Mockito.when(verificationService.verifyEmail(eq(userId), eq("ABC123"))).thenReturn(true);

        HttpResponse<String> sent = post("verification/send-email-code", "", userId);
        HttpResponse<String> verified = post("verification/email", "ABC123", userId);

        assertEquals(200, sent.statusCode());
        assertEquals(200, verified.statusCode());
        assertEquals("true", verified.body());
        Mockito.verify(verificationService).sendEmailCode(userId);
        Mockito.verify(verificationService).verifyEmail(userId, "ABC123");
    }

    @Test
    void verificationRoutesRejectAnonymousRequests() throws Exception {
        assertEquals(401, post("verification/send-email-code", "").statusCode());
        assertEquals(401, post("verification/email", "ABC123").statusCode());
        Mockito.verifyNoInteractions(verificationService);
    }

    @Test
    void logoutEndsSessionOfGatewayAndExpiresCookie() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        HttpRequest request = request("auth/logout")
                .header("X-User-Id", userId.toString())
                .header("X-Session-Id", sessionId.toString())
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        String cookie = response.headers().firstValue("Set-Cookie").orElseThrow();
        assertTrue(cookie.startsWith("session=;"), cookie);
        assertTrue(cookie.contains("Max-Age=0"), cookie);
        Mockito.verify(authService).logout(userId, sessionId);
    }

    @Test
    void logoutRequiresAuthenticatedIdentity() throws Exception {
        HttpResponse<String> response = post("auth/logout", "");

        assertEquals(401, response.statusCode());
        Mockito.verifyNoInteractions(authService);
    }

    @Test
    void changePasswordPassesUserSessionAndPasswords() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        HttpResponse<String> response = putPassword(
                "{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password\"}", userId, sessionId
        );

        assertEquals(200, response.statusCode());
        Mockito.verify(userService).changePassword(
                userId, sessionId, new PasswordChangeServiceDto("old-password", "new-password")
        );
    }

    @Test
    void changePasswordRejectsInvalidBodyBeforeCallingService() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        assertEquals(400, putPassword(
                "{\"currentPassword\":\"old-password\",\"newPassword\":\"short\"}", userId, sessionId
        ).statusCode());
        assertEquals(400, putPassword(
                "{\"currentPassword\":\"\",\"newPassword\":\"new-password\"}", userId, sessionId
        ).statusCode());
        assertEquals(400, putPassword("", userId, sessionId).statusCode());
        Mockito.verifyNoInteractions(userService);
    }

    @Test
    void wrongCurrentPasswordUsesForbiddenExceptionMapper() throws Exception {
        Mockito.doThrow(new WrongPasswordException("Current password is wrong"))
                .when(userService).changePassword(any(), any(), any());

        HttpResponse<String> response = putPassword(
                "{\"currentPassword\":\"wrong-password\",\"newPassword\":\"new-password\"}",
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        // Not 401, which signs the user out on the frontend
        assertEquals(403, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals("Current password is wrong", body.get("message").asText());
        assertEquals("Enter the current password of the account", body.get("probableSolution").asText());
    }

    @Test
    void changePasswordRequiresAuthenticatedIdentity() throws Exception {
        HttpResponse<String> response = putPassword(
                "{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password\"}", null, null
        );

        assertEquals(401, response.statusCode());
        Mockito.verifyNoInteractions(userService);
    }

    private HttpResponse<String> putPassword(String body, UUID userId, UUID sessionId) throws Exception {
        HttpRequest.Builder builder = request("user/password")
                .header("Content-Type", "application/json");
        if (userId != null) {
            builder.header("X-User-Id", userId.toString());
        }
        if (sessionId != null) {
            builder.header("X-Session-Id", sessionId.toString());
        }
        return client.send(builder.PUT(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return post(path, body, null);
    }

    private HttpResponse<String> post(String path, String body, UUID userId) throws Exception {
        HttpRequest.Builder builder = request(path)
                .header("Content-Type", body.startsWith("{") ? "application/json" : "text/plain");
        if (userId != null) {
            builder.header("X-User-Id", userId.toString());
        }
        return client.send(builder.POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, UUID userId) throws Exception {
        HttpRequest.Builder builder = request(path);
        if (userId != null) {
            builder.header("X-User-Id", userId.toString());
        }
        return client.send(builder.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + "api/v1/" + path))
                .header("User-Agent", "AuthServiceTest");
    }
}
