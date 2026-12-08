package team.anonyms.stockcalculator.authservice.mapper;

import org.mapstruct.Mapper;
import team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserToRegisterControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;

@Mapper
public interface UserMapper {
    UserToRegisterServiceDto userToRegisterControllerToServiceDto(
            UserToRegisterControllerDto userToRegisterControllerDto
    );

    UserControllerDto userServiceToControllerDto(UserServiceDto userServiceDto);

    PasswordChangeServiceDto passwordChangeControllerToServiceDto(
            PasswordChangeControllerDto passwordChangeControllerDto
    );
}
