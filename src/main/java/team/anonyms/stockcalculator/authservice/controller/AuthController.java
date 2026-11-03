package team.anonyms.stockcalculator.authservice.controller;

import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.NewCookie;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestResponse;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.mapper.AuthMapper;
import team.anonyms.stockcalculator.authservice.service.AuthService;

import java.util.UUID;

import static team.anonyms.stockcalculator.authservice.Constants.SESSION_TTL;

@Slf4j
@RequiredArgsConstructor
@Path("/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthMapper authMapper;

    public static NewCookie createSessionCookie(UUID sessionId) {
        return new NewCookie.Builder("session")
                .value(sessionId.toString())
                .path("/")
                .maxAge((int) SESSION_TTL.toSeconds())
                .httpOnly(true)
                .secure(true)
                .sameSite(NewCookie.SameSite.STRICT)
                .build();
    }

    @PermitAll
    @POST
    public RestResponse<Void> login(
            @Valid CredentialsControllerDto credentialsControllerDto,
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
}
