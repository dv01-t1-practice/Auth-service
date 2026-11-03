package team.anonyms.stockcalculator.authservice.mapper;

import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserToRegisterControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserMapperTest {

    private final UserMapper mapper = new UserMapperImpl();

    @Test
    void mapsRegistrationRequestToServiceDto() {
        UserToRegisterControllerDto input = new UserToRegisterControllerDto(
                "test@mail.com", "password123"
        );

        UserToRegisterServiceDto result = mapper.userToRegisterControllerToServiceDto(input);

        assertEquals(new UserToRegisterServiceDto("test@mail.com", "password123"), result);
    }

    @Test
    void mapsUserDetailsToControllerDto() {
        UUID userId = UUID.randomUUID();
        UserServiceDto input = new UserServiceDto(userId, "test@mail.com", true);

        UserControllerDto result = mapper.userServiceToControllerDto(input);

        assertEquals(new UserControllerDto(userId, "test@mail.com", true), result);
    }

    @Test
    void handlesNullSourceDtos() {
        assertNull(mapper.userToRegisterControllerToServiceDto(null));
        assertNull(mapper.userServiceToControllerDto(null));
    }
}
