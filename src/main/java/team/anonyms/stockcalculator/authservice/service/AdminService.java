package team.anonyms.stockcalculator.authservice.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.admin.AllowedEmailToAddServiceDto;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.repository.AllowedEmailRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administration of the emails users may register with. Removing an email from them keeps an account registered
 * with it: it only stops new registrations.
 */
@RequiredArgsConstructor
@ApplicationScoped
public class AdminService {
    private final AllowedEmailRepository allowedEmailRepository;

    public List<AllowedEmailServiceDto> getAllowedEmails() {
        return allowedEmailRepository.listLatestFirst().stream()
                .map(allowedEmail -> new AllowedEmailServiceDto(
                        allowedEmail.getId(),
                        allowedEmail.getEmail(),
                        allowedEmail.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public void addAllowedEmail(AllowedEmailToAddServiceDto allowedEmailToAddServiceDto) {
        String email = AllowedEmail.normalize(allowedEmailToAddServiceDto.email());

        if (allowedEmailRepository.findByEmail(email).isPresent()) {
            throw new EntityAlreadyExistsException("Email is already allowed; email=" + email);
        }

        allowedEmailRepository.persist(
                AllowedEmail.builder()
                .email(email)
                .createdAt(Instant.now())
                .build()
        );
    }

    @Transactional
    public void deleteAllowedEmail(UUID allowedEmailId) {
        if (!allowedEmailRepository.deleteById(allowedEmailId)) {
            throw new EntityNotFoundException("Allowed email is not found; id=" + allowedEmailId);
        }
    }
}
