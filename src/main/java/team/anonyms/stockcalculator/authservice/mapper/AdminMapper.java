package team.anonyms.stockcalculator.authservice.mapper;

import org.mapstruct.Mapper;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailToAddControllerDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;

import java.util.List;

@Mapper
public interface AdminMapper {
    AllowedEmailToAddServiceDto allowedEmailToAddControllerToServiceDto(
            AllowedEmailToAddControllerDto allowedEmailToAddControllerDto
    );

    AllowedEmailControllerDto allowedEmailServiceToControllerDto(AllowedEmailServiceDto allowedEmailServiceDto);

    List<AllowedEmailControllerDto> allowedEmailsServiceToControllerDto(
            List<AllowedEmailServiceDto> allowedEmailServiceDtos
    );
}
