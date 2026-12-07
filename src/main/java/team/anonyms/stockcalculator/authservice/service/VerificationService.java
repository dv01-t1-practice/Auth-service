package team.anonyms.stockcalculator.authservice.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.Constants;
import team.anonyms.stockcalculator.authservice.dto.service.kafka.EmailMessage;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
@ApplicationScoped
public class VerificationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String SYMBOLS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;

    private final EmailCodeRepository emailCodeRepository;
    private final UserRepository userRepository;

    private final KafkaProducerService kafkaProducerService;

    @Transactional
    public void sendEmailCode(UUID userId) {
        User user = userRepository.findById(userId);

        if (user == null) {
            throw new EntityNotFoundException("User is not found; id=" + userId);
        }

        StringBuilder stringBuilder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            stringBuilder.append(SYMBOLS.charAt(RANDOM.nextInt(SYMBOLS.length())));
        }
        Instant expiration = Instant.now().plus(Constants.EMAIL_CODE_TTL);

        // A user has one code: a code sent again replaces the previous one
        EmailCode emailCode = emailCodeRepository.findByUser(user);
        if (emailCode == null) {
            emailCodeRepository.persist(EmailCode.builder()
                    .code(stringBuilder.toString())
                    .expiration(expiration)
                    .user(user)
                    .build());
        } else {
            emailCode.setCode(stringBuilder.toString());
            emailCode.setExpiration(expiration);
        }

        kafkaProducerService.sendEmail(
                new EmailMessage(
                        user.getEmail(),
                        "DV01 verification code",
                        "your email verification code:" + stringBuilder
                )
        );
    }

    @Transactional
    public Boolean verifyEmail(UUID userId, String code) {
        User user = userRepository.findById(userId);

        if (user == null) {
            throw new EntityNotFoundException("User is not found; id=" + userId);
        }

        EmailCode emailCode = emailCodeRepository.findByUser(user);

        if (emailCode == null) {
            throw new EntityNotFoundException("EmailCode is not found; code=" + code);
        }

        if (!emailCode.getCode().equals(code) || emailCode.getExpiration().isBefore(Instant.now())) {
            return false;
        }

        user.setIsVerified(true);
        userRepository.persist(user);
        // A code verifies once
        emailCodeRepository.delete(emailCode);

        return true;
    }
}