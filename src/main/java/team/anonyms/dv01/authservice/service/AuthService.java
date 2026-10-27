package team.anonyms.dv01.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.dv01.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.dv01.authservice.entity.Session;
import team.anonyms.dv01.authservice.entity.User;
import team.anonyms.dv01.authservice.repository.SessionRepository;
import team.anonyms.dv01.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
@ApplicationScoped
public class AuthService {
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;

    @Transactional
    public UUID login(CredentialsServiceDto credentialsServiceDto) {
        User userToLogin = userRepository.findByEmail(credentialsServiceDto.email()).orElseThrow(
                () -> new EntityNotFoundException("User not found; email=" + credentialsServiceDto.email())
        );

        if (!BcryptUtil.matches(credentialsServiceDto.password(), userToLogin.getPassword())) {
            return null;
        }

        Session session = Session.builder()
                .user(userToLogin)
                .userAgent(credentialsServiceDto.userAgent())
                .userIpAddress(credentialsServiceDto.userIpAddress())
                .createdAt(Instant.now())
                .build();

        sessionRepository.persist(session);
        sessionRepository.persistToRedis(session);

        return session.getId();
    }
}
