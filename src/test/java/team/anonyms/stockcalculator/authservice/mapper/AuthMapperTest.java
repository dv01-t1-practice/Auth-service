package team.anonyms.stockcalculator.authservice.mapper;

import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthMapperTest {

    private final AuthMapper mapper = new AuthMapperImpl();

    @Test
    void mapsCredentialsAndRequestMetadata() {
        CredentialsControllerDto input = new CredentialsControllerDto(
                "test@mail.com", "password123"
        );

        CredentialsServiceDto result = mapper.credentialsControllerToServiceDto(
                input, "test-agent", "127.0.0.1"
        );

        assertEquals(new CredentialsServiceDto(
                "test@mail.com", "password123", "test-agent", "127.0.0.1"
        ), result);
    }

    @Test
    void mapsAbsentRequestMetadataAsNull() {
        CredentialsControllerDto input = new CredentialsControllerDto(
                "test@mail.com", "password123"
        );

        CredentialsServiceDto result = mapper.credentialsControllerToServiceDto(input, null, null);

        assertEquals("test@mail.com", result.email());
        assertEquals("password123", result.password());
        assertNull(result.userAgent());
        assertNull(result.userIpAddress());
    }

    @Test
    void returnsNullWhenAllInputsAreNull() {
        assertNull(mapper.credentialsControllerToServiceDto(null, null, null));
    }
}
