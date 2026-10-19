package team.anonyms.dv01.authservice.dto.controller;

public record ErrorMessageDto(
        String message,
        String probableSolution
) {
}
