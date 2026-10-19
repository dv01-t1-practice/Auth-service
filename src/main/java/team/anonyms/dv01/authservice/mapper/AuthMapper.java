package team.anonyms.dv01.authservice.mapper;

import org.mapstruct.Mapper;
import team.anonyms.dv01.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.dv01.authservice.dto.service.auth.CredentialsServiceDto;

@Mapper
public interface AuthMapper {
    CredentialsServiceDto credentialsControllerToServiceDto(
            CredentialsControllerDto credentialsControllerDto,
            String userAgent,
            String userIpAddress
    );
}
