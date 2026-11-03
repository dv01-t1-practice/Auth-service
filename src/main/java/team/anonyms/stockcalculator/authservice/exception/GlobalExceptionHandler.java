package team.anonyms.stockcalculator.authservice.exception;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import team.anonyms.stockcalculator.authservice.dto.controller.ErrorMessageDto;

@Slf4j
@SuppressWarnings(value = {"unused"})
public class GlobalExceptionHandler {
    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleEntityAlreadyExistsException(EntityAlreadyExistsException e) {
        log.atError()
                .setMessage(e.getMessage())
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.CONFLICT,
                new ErrorMessageDto(
                        e.getMessage(),
                        "Change a value of the field which invokes the conflict"
                )
        ).build();
    }

    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleEntityNotFoundException(EntityNotFoundException e) {
        log.atError()
                .setMessage(e.getMessage())
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.NOT_FOUND,
                new ErrorMessageDto(
                        e.getMessage(),
                        "An entity you are trying to find either never existed or just deleted"
                )
        ).build();
    }
}
