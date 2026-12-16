package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.dto.service.auth.CredentialsServiceDto;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.repository.SessionRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
@ApplicationScoped
public class AuthService {
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;

    /**
     * Emails of users are stored normalized, see {@link AllowedEmail#normalize(String)}, so they sign in with an email
     * in any case
     */
    @Transactional
    public UUID login(CredentialsServiceDto credentialsServiceDto) {
        String email = AllowedEmail.normalize(credentialsServiceDto.email());
        User userToLogin = userRepository.findByEmail(email).orElseThrow(
                () -> new EntityNotFoundException("User not found; email=" + email)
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

    /**
     * Ends a session of the user; a session of another user stays. The database keeps every session of Redis, so a
     * session it does not have is not in Redis either
     */
    @Transactional
    public void logout(UUID userId, UUID sessionId) {
        // The gateway sends a session together with its own user: the user condition only guards against a wrong pair
        if (sessionRepository.delete("id = ?1 and user.id = ?2", sessionId, userId) > 0) {
            sessionRepository.deleteFromRedis(sessionId);
        }
    }

    /**
     * Ends every session of the user except one
     *
     * @param keptSessionId the session that stays, or {@code null} to end every session
     */
    @Transactional
    public void logoutOtherSessions(UUID userId, UUID keptSessionId) {
        for (Session session : sessionRepository.list("user.id", userId)) {
            if (!session.getId().equals(keptSessionId)) {
                sessionRepository.deleteFromRedis(session.getId());
                sessionRepository.delete(session);
            }
        }
    }
}
