package team.anonyms.dv01.authservice.mapper;

import org.mapstruct.Mapper;
import team.anonyms.dv01.authservice.dto.controller.user.UserControllerDto;
import team.anonyms.dv01.authservice.dto.controller.user.UserToRegisterControllerDto;
import team.anonyms.dv01.authservice.dto.service.user.UserServiceDto;
import team.anonyms.dv01.authservice.dto.service.user.UserToRegisterServiceDto;

@Mapper
public interface UserMapper {
    UserToRegisterServiceDto userToRegisterControllerToServiceDto(
            UserToRegisterControllerDto userToRegisterControllerDto
    );

    UserControllerDto userServiceToControllerDto(UserServiceDto userServiceDto);
}
