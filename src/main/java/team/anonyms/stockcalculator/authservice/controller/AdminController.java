package team.anonyms.stockcalculator.authservice.controller;

import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.jboss.resteasy.reactive.RestPath;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailToAddControllerDto;
import team.anonyms.stockcalculator.authservice.mapper.AdminMapper;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.AdminService;

import java.util.List;
import java.util.UUID;

import static team.anonyms.stockcalculator.authservice.Constants.ADMIN_ROLE;

/**
 * Only administrators may call it: users can register only with the emails they allow
 */
@Slf4j
@RequiredArgsConstructor
@RolesAllowed(ADMIN_ROLE)
@Path("/admin")
public class AdminController {
    private final AdminService adminService;
    private final AdminMapper adminMapper;

    private final AuthenticatedUser authenticatedUser;

    @GET
    @Path("/allowed-email")
    @ResponseStatus(200)
    public List<AllowedEmailControllerDto> getAllowedEmails() {
        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "GET /admin/allowed-email")
                .addKeyValue("userId", authenticatedUser.getId())
                .log();

        return adminMapper.allowedEmailsServiceToControllerDto(adminService.getAllowedEmails());
    }

    @POST
    @Path("/allowed-email")
    @ResponseStatus(201)
    public void addAllowedEmail(
            @NotNull(message = "is required") @Valid AllowedEmailToAddControllerDto allowedEmailToAddControllerDto
    ) {
        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "POST /admin/allowed-email")
                .addKeyValue("userId", authenticatedUser.getId())
                .log();

        adminService.addAllowedEmail(
                adminMapper.allowedEmailToAddControllerToServiceDto(allowedEmailToAddControllerDto)
        );
    }

    @DELETE
    @Path("/allowed-email/{allowedEmailId}")
    @ResponseStatus(204)
    public void deleteAllowedEmail(@RestPath UUID allowedEmailId) {
        log.atInfo()
                .setMessage("API endpoint is called")
                .addKeyValue("API endpoint", "DELETE /admin/allowed-email/{allowedEmailId}")
                .addKeyValue("userId", authenticatedUser.getId())
                .addKeyValue("allowedEmailId", allowedEmailId)
                .log();

        adminService.deleteAllowedEmail(allowedEmailId);
    }
}
