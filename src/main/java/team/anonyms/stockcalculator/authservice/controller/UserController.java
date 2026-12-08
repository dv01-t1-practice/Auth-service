package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.jboss.resteasy.reactive.RestHeader;
import team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserControllerDto;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserToRegisterControllerDto;
import team.anonyms.stockcalculator.authservice.mapper.UserMapper;
import team.anonyms.stockcalculator.authservice.service.UserService;

import java.util.UUID;

import static team.anonyms.stockcalculator.authservice.Constants.SESSION_ID_HEADER;

@Slf4j
@RequiredArgsConstructor
@Path("/user")
public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;

    private final AuthenticatedUser authenticatedUser;

    @Authenticated
    @GET
    @ResponseStatus(200)
    public UserControllerDto me() {
        UUID userId = authenticatedUser.getId();

        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "GET /user")
                .addKeyValue("userId", userId)
                .log();

        return userMapper.userServiceToControllerDto(userService.me(userId));
    }

    @PermitAll
    @POST
    @ResponseStatus(201)
    public void register(@Valid UserToRegisterControllerDto userToRegisterControllerDto) {
        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "POST /user")
                .log();

        userService.register(userMapper.userToRegisterControllerToServiceDto(userToRegisterControllerDto));
    }

    @Authenticated
    @PUT
    @Path("/email")
    @ResponseStatus(200)
    public void update(@Valid String email) {
        UUID userId = authenticatedUser.getId();

        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "PUT /user")
                .addKeyValue("userId", userId)
                .log();

        userService.update(userId, email);
    }

    /**
     * Changes the password; other sessions of the user end
     *
     * @param sessionId the session of the request, sent by the gateway: it stays
     */
    @Authenticated
    @PUT
    @Path("/password")
    @ResponseStatus(200)
    public void changePassword(
            @NotNull @Valid PasswordChangeControllerDto passwordChangeControllerDto,
            @RestHeader(SESSION_ID_HEADER) UUID sessionId
    ) {
        UUID userId = authenticatedUser.getId();

        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "PUT /user/password")
                .addKeyValue("userId", userId)
                .log();

        userService.changePassword(
                userId,
                sessionId,
                userMapper.passwordChangeControllerToServiceDto(passwordChangeControllerDto)
        );
    }
}
