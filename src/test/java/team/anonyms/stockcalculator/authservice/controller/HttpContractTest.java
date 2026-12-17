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
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EmailNotAllowedException;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.service.AdminService;
import team.anonyms.stockcalculator.authservice.service.AuthService;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;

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
    AdminService adminService;

    @BeforeEach
    void resetMocks() {
        Mockito.reset(authService, userService, adminService);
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
        // Every wrong field is named, so the frontend can show what to correct
        JsonNode body = json.readTree(response.body());
        assertEquals(
                "Request is not valid: email must be a valid email, e.g. name@example.com; "
                        + "password must have 8 to 128 characters",
                body.get("message").asText()
        );
        assertEquals("Correct the fields and send the request again", body.get("probableSolution").asText());
        Mockito.verifyNoInteractions(userService);
    }

    @Test
    void loginRejectsEmptyBodyBeforeCallingService() throws Exception {
        HttpRequest request = request("auth")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(400, response.statusCode());
        assertEquals("Request is not valid: body is required", json.readTree(response.body()).get("message").asText());
        Mockito.verifyNoInteractions(authService);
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
    void registrationOfEmailThatIsNotAllowedUsesForbiddenExceptionMapper() throws Exception {
        Mockito.doThrow(new EmailNotAllowedException("Email is not allowed to register"))
                .when(userService).register(any());

        HttpResponse<String> response = post(
                "user", "{\"email\":\"stranger@example.com\",\"password\":\"password123\"}"
        );

        assertEquals(403, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals("Email is not allowed to register", body.get("message").asText());
        assertEquals("Ask an administrator to allow the email", body.get("probableSolution").asText());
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
        Mockito.when(userService.me(userId))
                .thenReturn(new UserServiceDto(userId, "user@example.com", User.Role.ADMIN));

        HttpResponse<String> response = get("user", userId);

        assertEquals(200, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals(userId.toString(), body.get("id").asText());
        assertEquals("user@example.com", body.get("email").asText());
        assertEquals("ADMIN", body.get("role").asText());
        assertFalse(body.has("isVerified"));
        Mockito.verify(userService).me(userId);
    }

    @Test
    void emailChangeRouteNoLongerExists() throws Exception {
        HttpRequest request = request("user/email")
                .header("X-User-Id", UUID.randomUUID().toString())
                .header("Content-Type", "text/plain")
                .PUT(HttpRequest.BodyPublishers.ofString("new@example.com"))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(404, response.statusCode());
    }

    @Test
    void verificationRoutesNoLongerExist() throws Exception {
        UUID userId = UUID.randomUUID();

        assertEquals(404, post("verification/send-email-code", "", userId).statusCode());
        assertEquals(404, post("verification/email", "ABC123", userId).statusCode());
    }

    @Test
    void adminRoutesRejectAnonymousRequests() throws Exception {
        assertEquals(401, get("admin/allowed-email", null).statusCode());
        assertEquals(401, post("admin/allowed-email", "{\"email\":\"new@example.com\"}").statusCode());
        assertEquals(401, delete("admin/allowed-email/" + UUID.randomUUID(), null).statusCode());
        Mockito.verifyNoInteractions(adminService);
    }

    @Test
    void adminRoutesRejectUsersWithoutAdminRole() throws Exception {
        UUID userId = UUID.randomUUID();
        Mockito.when(userService.findRole(userId)).thenReturn(Optional.of(User.Role.USER));

        HttpResponse<String> list = get("admin/allowed-email", userId);
        HttpResponse<String> add = post("admin/allowed-email", "{\"email\":\"new@example.com\"}", userId);
        HttpResponse<String> deleted = delete("admin/allowed-email/" + UUID.randomUUID(), userId);

        assertEquals(403, list.statusCode());
        assertEquals(403, add.statusCode());
        assertEquals(403, deleted.statusCode());
        JsonNode body = json.readTree(list.body());
        assertEquals("Endpoint is available only to administrators", body.get("message").asText());
        assertEquals("Sign in with an account of an administrator", body.get("probableSolution").asText());
        Mockito.verifyNoInteractions(adminService);
    }

    @Test
    void adminListsAllowedEmails() throws Exception {
        UUID adminId = admin();
        UUID allowedEmailId = UUID.randomUUID();
        Mockito.when(adminService.getAllowedEmails()).thenReturn(List.of(
                new AllowedEmailServiceDto(allowedEmailId, "user@example.com", Instant.parse("2026-12-16T10:00:00Z"))
        ));

        HttpResponse<String> response = get("admin/allowed-email", adminId);

        assertEquals(200, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals(1, body.size());
        assertEquals(allowedEmailId.toString(), body.get(0).get("id").asText());
        assertEquals("user@example.com", body.get(0).get("email").asText());
        assertEquals("2026-12-16T10:00:00Z", body.get(0).get("createdAt").asText());
    }

    @Test
    void adminAddsAllowedEmail() throws Exception {
        UUID adminId = admin();

        HttpResponse<String> response = post("admin/allowed-email", "{\"email\":\"new@example.com\"}", adminId);

        assertEquals(201, response.statusCode());
        Mockito.verify(adminService).addAllowedEmail(new AllowedEmailToAddServiceDto("new@example.com"));
    }

    @Test
    void adminAddRejectsInvalidBodyBeforeCallingService() throws Exception {
        UUID adminId = admin();

        assertEquals(400, post("admin/allowed-email", "{\"email\":\"invalid\"}", adminId).statusCode());
        assertEquals(400, post("admin/allowed-email", "{\"email\":\"\"}", adminId).statusCode());
        Mockito.verifyNoInteractions(adminService);
    }

    @Test
    void adminAddOfAllowedEmailUsesConflictExceptionMapper() throws Exception {
        UUID adminId = admin();
        Mockito.doThrow(new EntityAlreadyExistsException("Email is already allowed"))
                .when(adminService).addAllowedEmail(any());

        HttpResponse<String> response = post("admin/allowed-email", "{\"email\":\"taken@example.com\"}", adminId);

        assertEquals(409, response.statusCode());
        assertEquals("Email is already allowed", json.readTree(response.body()).get("message").asText());
    }

    @Test
    void adminDeletesAllowedEmail() throws Exception {
        UUID adminId = admin();
        UUID allowedEmailId = UUID.randomUUID();

        HttpResponse<String> response = delete("admin/allowed-email/" + allowedEmailId, adminId);

        assertEquals(204, response.statusCode());
        Mockito.verify(adminService).deleteAllowedEmail(allowedEmailId);
    }

    @Test
    void adminDeleteOfUnknownEmailUsesNotFoundExceptionMapper() throws Exception {
        UUID adminId = admin();
        UUID allowedEmailId = UUID.randomUUID();
        Mockito.doThrow(new EntityNotFoundException("Allowed email is not found"))
                .when(adminService).deleteAllowedEmail(allowedEmailId);

        HttpResponse<String> response = delete("admin/allowed-email/" + allowedEmailId, adminId);

        assertEquals(404, response.statusCode());
        assertEquals("Allowed email is not found", json.readTree(response.body()).get("message").asText());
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
        Mockito.verify(userService, Mockito.never()).changePassword(any(), any(), any());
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

    private UUID admin() {
        UUID adminId = UUID.randomUUID();
        Mockito.when(userService.findRole(adminId)).thenReturn(Optional.of(User.Role.ADMIN));
        return adminId;
    }

    private HttpResponse<String> delete(String path, UUID userId) throws Exception {
        HttpRequest.Builder builder = request(path);
        if (userId != null) {
            builder.header("X-User-Id", userId.toString());
        }
        return client.send(builder.DELETE().build(), HttpResponse.BodyHandlers.ofString());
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
