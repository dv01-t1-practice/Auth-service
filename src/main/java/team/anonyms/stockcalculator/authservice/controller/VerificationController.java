package team.anonyms.stockcalculator.authservice.controller;

import io.quarkus.security.Authenticated;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.ResponseStatus;
import team.anonyms.stockcalculator.authservice.security.AuthenticatedUser;
import team.anonyms.stockcalculator.authservice.service.VerificationService;

@Slf4j
@RequiredArgsConstructor
@Path("/verification")
public class VerificationController {
    private final VerificationService verificationService;

    private final AuthenticatedUser authenticatedUser;

    @Authenticated
    @POST
    @Path("/send-email-code")
    @ResponseStatus(200)
    public void sendEmailCode() {
        verificationService.sendEmailCode(authenticatedUser.getId());
    }

    @Authenticated
    @POST
    @Path("/email")
    @ResponseStatus(200)
    public Boolean verifyEmail(String code) {
        return verificationService.verifyEmail(authenticatedUser.getId(), code);
    }
}
