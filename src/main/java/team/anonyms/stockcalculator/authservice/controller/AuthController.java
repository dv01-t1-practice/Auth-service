package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.security.Authenticated;
import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.NewCookie;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestHeader;
import org.jboss.resteasy.reactive.RestResponse;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.mapper.AuthMapper;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.AuthService;

import java.util.UUID;

import static team.anonyms.stockcalculator.authservice.Constants.SESSION_ID_HEADER;
import static team.anonyms.stockcalculator.authservice.Constants.SESSION_TTL;

@Slf4j
@RequiredArgsConstructor
@Path("/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthMapper authMapper;

    private final AuthenticatedUser authenticatedUser;

    public static NewCookie createSessionCookie(UUID sessionId) {
        return sessionCookie(sessionId.toString(), (int) SESSION_TTL.toSeconds());
    }

    /**
     * A session cookie that makes the browser delete the cookie it has
     */
    public static NewCookie createExpiredSessionCookie() {
        return sessionCookie("", 0);
    }

    private static NewCookie sessionCookie(String value, int maxAge) {
        return new NewCookie.Builder("session")
                .value(value)
                .path("/")
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(true)
                .sameSite(NewCookie.SameSite.STRICT)
                .build();
    }

    @PermitAll
    @POST
    public RestResponse<Void> login(
            @NotNull(message = "is required") @Valid CredentialsControllerDto credentialsControllerDto,
            @Context HttpServerRequest request
    ) {
        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "POST /auth")
                .log();

        UUID sessionId = authService.login(
                authMapper.credentialsControllerToServiceDto(
                        credentialsControllerDto,
                        request.getHeader("User-Agent"),
                        request.remoteAddress().hostAddress()
                )
        );

        if (sessionId == null) {
            return RestResponse.status(RestResponse.Status.UNAUTHORIZED);
        }

        return RestResponse.ResponseBuilder
                .<Void>create(RestResponse.Status.OK)
                .cookie(createSessionCookie(sessionId))
                .build();
    }

    /**
     * Ends the session of the request and deletes its cookie
     *
     * @param sessionId the session, sent by the gateway
     */
    @Authenticated
    @POST
    @Path("/logout")
    public RestResponse<Void> logout(@RestHeader(SESSION_ID_HEADER) UUID sessionId) {
        UUID userId = authenticatedUser.getId();

        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "POST /auth/logout")
                .addKeyValue("userId", userId)
                .log();

        if (sessionId != null) {
            authService.logout(userId, sessionId);
        } else {
            // The cookie is deleted, but the session stays in Redis till it expires
            log.atWarn()
                    .setMessage("Session is not ended: its ID is not sent by the gateway")
                    .addKeyValue("userId", userId)
                    .log();
        }

        return RestResponse.ResponseBuilder
                .<Void>create(RestResponse.Status.OK)
                .cookie(createExpiredSessionCookie())
                .build();
    }
}
