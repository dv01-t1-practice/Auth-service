package team.anonyms.stockcalculator.authservice.mapper;

import org.mapstruct.Mapper;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;

@Mapper
public interface AuthMapper {
    CredentialsServiceDto credentialsControllerToServiceDto(
            CredentialsControllerDto credentialsControllerDto,
            String userAgent,
            String userIpAddress
    );
}
