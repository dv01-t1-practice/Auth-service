package team.anonyms.stockcalculator.authservice.dto.controller;

import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * Body of every error response.
 * <p>
 * Only exception mappers return it, and Quarkus does not register their types for reflection. Without
 * {@link RegisterForReflection} Jackson cannot serialize it in the native image, so every error becomes 500.
 */
@RegisterForReflection
public record ErrorMessageDto(
        String message,
        String probableSolution
) {
}
