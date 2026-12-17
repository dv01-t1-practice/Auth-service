package team.anonyms.stockcalculator.authservice.exception;

import io.quarkus.security.ForbiddenException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import team.anonyms.stockcalculator.authservice.dto.controller.ErrorMessageDto;

import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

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

    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleEmailNotAllowedException(EmailNotAllowedException e) {
        log.atWarn()
                .setMessage(e.getMessage())
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.FORBIDDEN,
                new ErrorMessageDto(
                        e.getMessage(),
                        "Ask an administrator to allow the email"
                )
        ).build();
    }

    /**
     * An endpoint of a role the user does not have, e.g. of administrators
     */
    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleForbiddenException(ForbiddenException e) {
        log.atWarn()
                .setMessage("Endpoint of another role is called")
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.FORBIDDEN,
                new ErrorMessageDto(
                        "Endpoint is available only to administrators",
                        "Sign in with an account of an administrator"
                )
        ).build();
    }

    /**
     * Fields of a request break their constraints, e.g. an email without @. Quarkus answers it with a report without
     * a message, so the frontend could show only "Invalid request".
     *
     * @return e.g. "Request is not valid: email must be a valid email, e.g. name@example.com; password is required"
     */
    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleConstraintViolationException(ConstraintViolationException e) {
        // Values are not cited, so passwords never get into the response or the log
        String violations = e.getConstraintViolations().stream()
                .collect(Collectors.groupingBy(
                        GlobalExceptionHandler::fieldOf,
                        TreeMap::new,
                        Collectors.mapping(ConstraintViolation::getMessage, Collectors.toCollection(TreeSet::new))
                ))
                .entrySet().stream()
                .map(field -> field.getKey() + " " + String.join(", ", field.getValue()))
                .collect(Collectors.joining("; "));

        log.atWarn()
                .setMessage("Request is not valid")
                .addKeyValue("violations", violations)
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.BAD_REQUEST,
                new ErrorMessageDto(
                        "Request is not valid: " + violations,
                        "Correct the fields and send the request again"
                )
        ).build();
    }

    /**
     * @return the name of the field, e.g. email; "body" if the whole body is missing
     */
    static String fieldOf(ConstraintViolation<?> violation) {
        String field = "body";
        for (Path.Node node : violation.getPropertyPath()) {
            if (node.getKind() == ElementKind.PROPERTY) {
                field = node.getName();
            }
        }

        return field;
    }

    // Not 401: the frontend treats 401 as the end of the session and signs the user out
    @ServerExceptionMapper
    public RestResponse<ErrorMessageDto> handleWrongPasswordException(WrongPasswordException e) {
        log.atWarn()
                .setMessage(e.getMessage())
                .log();

        return RestResponse.ResponseBuilder.create(
                RestResponse.Status.FORBIDDEN,
                new ErrorMessageDto(
                        e.getMessage(),
                        "Enter the current password of the account"
                )
        ).build();
    }
}
