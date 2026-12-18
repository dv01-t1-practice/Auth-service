package team.anonyms.stockcalculator.authservice.mapper;

import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailToAddControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdminMapperTest {

    private final AdminMapper mapper = new AdminMapperImpl();

    @Test
    void mapsAllowedEmailToAddToServiceDto() {
        AllowedEmailToAddServiceDto result = mapper.allowedEmailToAddControllerToServiceDto(
                new AllowedEmailToAddControllerDto("new@mail.com")
        );

        assertEquals(new AllowedEmailToAddServiceDto("new@mail.com"), result);
    }

    @Test
    void mapsAllowedEmailsToControllerDtos() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-16T10:00:00Z");

        List<AllowedEmailControllerDto> result = mapper.allowedEmailsServiceToControllerDto(
                List.of(new AllowedEmailServiceDto(id, "user@mail.com", createdAt))
        );

        assertEquals(List.of(new AllowedEmailControllerDto(id, "user@mail.com", createdAt)), result);
    }

    @Test
    void handlesNullSourceDtos() {
        assertNull(mapper.allowedEmailToAddControllerToServiceDto(null));
        assertNull(mapper.allowedEmailServiceToControllerDto(null));
        assertNull(mapper.allowedEmailsServiceToControllerDto(null));
    }
}
