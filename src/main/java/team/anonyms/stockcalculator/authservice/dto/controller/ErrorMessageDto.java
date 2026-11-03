package team.anonyms.stockcalculator.authservice.dto.controller;

public record ErrorMessageDto(
        String message,
        String probableSolution
) {
}
