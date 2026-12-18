package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.SocketAddress;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.ws.rs.core.NewCookie;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.Constants;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.mapper.AuthMapper;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.AuthService;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusComponentTest
class AuthControllerTest {

    @InjectMock
    AuthService authService;

    @InjectMock
    AuthMapper authMapper;

    @InjectMock
    AuthenticatedUser authenticatedUser;

    @Inject
    AuthController authController;

    @Test
    void loginReturnsSessionCookieForValidCredentials() {
        CredentialsControllerDto input = new CredentialsControllerDto("test@mail.com", "password123");
        CredentialsServiceDto mapped = new CredentialsServiceDto(
                input.email(), input.password(), "test-agent", "127.0.0.1"
        );
        HttpServerRequest request = requestWithUserAgentAndIp();
        UUID sessionId = UUID.randomUUID();
        Mockito.when(authMapper.credentialsControllerToServiceDto(
                Mockito.same(input), Mockito.nullable(String.class), Mockito.eq("127.0.0.1")
        )).thenReturn(mapped);
        Mockito.when(authService.login(mapped)).thenReturn(sessionId);

        RestResponse<Void> response = authController.login(input, request);

        assertEquals(200, response.getStatus());
        NewCookie cookie = response.getCookies().get("session");
        assertNotNull(cookie);
        assertEquals(sessionId.toString(), cookie.getValue());
        assertEquals("/", cookie.getPath());
        assertEquals((int) Constants.SESSION_TTL.toSeconds(), cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.isSecure());
        assertEquals(NewCookie.SameSite.STRICT, cookie.getSameSite());
        Mockito.verify(authMapper).credentialsControllerToServiceDto(
                input, "test-agent", "127.0.0.1"
        );
        Mockito.verify(authService).login(mapped);
    }

    @Test
    void loginReturnsUnauthorizedWithoutCookieWhenCredentialsAreRejected() {
        CredentialsControllerDto input = new CredentialsControllerDto("test@mail.com", "wrongpass");
        CredentialsServiceDto mapped = new CredentialsServiceDto(
                input.email(), input.password(), "test-agent", "127.0.0.1"
        );
        HttpServerRequest request = requestWithUserAgentAndIp();
        Mockito.when(authMapper.credentialsControllerToServiceDto(
                Mockito.same(input), Mockito.nullable(String.class), Mockito.eq("127.0.0.1")
        )).thenReturn(mapped);

        RestResponse<Void> response = authController.login(input, request);

        assertEquals(401, response.getStatus());
        assertTrue(response.getCookies().isEmpty());
        Mockito.verify(authService).login(mapped);
    }

    @Test
    void loginPropagatesUnknownUserWithoutIssuingCookie() {
        CredentialsControllerDto input = new CredentialsControllerDto("missing@mail.com", "password123");
        CredentialsServiceDto mapped = new CredentialsServiceDto(
                input.email(), input.password(), "test-agent", "127.0.0.1"
        );
        HttpServerRequest request = requestWithUserAgentAndIp();
        Mockito.when(authMapper.credentialsControllerToServiceDto(
                Mockito.same(input), Mockito.nullable(String.class), Mockito.eq("127.0.0.1")
        )).thenReturn(mapped);
        EntityNotFoundException failure = new EntityNotFoundException("User not found");
        Mockito.when(authService.login(mapped)).thenThrow(failure);

        EntityNotFoundException thrown = assertThrows(
                EntityNotFoundException.class,
                () -> authController.login(input, request)
        );

        assertEquals(failure, thrown);
    }

    @Test
    void logoutEndsSessionAndExpiresCookie() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        Mockito.when(authenticatedUser.getId()).thenReturn(userId);

        RestResponse<Void> response = authController.logout(sessionId);

        assertEquals(200, response.getStatus());
        NewCookie cookie = response.getCookies().get("session");
        assertNotNull(cookie);
        assertEquals("", cookie.getValue());
        // The same attributes as the cookie of login, or the browser keeps that cookie
        assertEquals("/", cookie.getPath());
        assertEquals(0, cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.isSecure());
        assertEquals(NewCookie.SameSite.STRICT, cookie.getSameSite());
        Mockito.verify(authService).logout(userId, sessionId);
    }

    @Test
    void logoutWithoutSessionIdOnlyExpiresCookie() {
        Mockito.when(authenticatedUser.getId()).thenReturn(UUID.randomUUID());

        RestResponse<Void> response = authController.logout(null);

        assertEquals(200, response.getStatus());
        assertEquals(0, response.getCookies().get("session").getMaxAge());
        Mockito.verifyNoInteractions(authService);
    }

    private static HttpServerRequest requestWithUserAgentAndIp() {
        HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
        Mockito.when(request.getHeader("User-Agent")).thenReturn("test-agent");
        Mockito.when(request.remoteAddress()).thenReturn(
                SocketAddress.inetSocketAddress(12345, "127.0.0.1")
        );
        return request;
    }
}
