package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EmailNotAllowedException;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.repository.AllowedEmailRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.util.Optional;
import java.util.UUID;


@RequiredArgsConstructor
@ApplicationScoped
public class UserService {
    private final UserRepository userRepository;
    private final AllowedEmailRepository allowedEmailRepository;
    private final AuthService authService;

    public UserServiceDto me(UUID userId) {
        User user = userRepository.findById(userId);

        if (user == null) {
            throw new EntityNotFoundException("User is not found; id=" + userId);
        }

        return new UserServiceDto(user.getId(), user.getEmail(), user.getRole());
    }

    /**
     * @return role of the user, or empty if there is no such user
     */
    @Transactional
    public Optional<User.Role> findRole(UUID userId) {
        return Optional.ofNullable(userRepository.findById(userId)).map(User::getRole);
    }

    /**
     * Registers a user with the {@link User.Role#USER} role. The email is stored as it is allowed, see
     * {@link AllowedEmail#normalize(String)}: an allowed email gives one account, whatever its case is
     *
     * @throws EmailNotAllowedException if an administrator has not allowed the email
     */
    @Transactional
    public void register(UserToRegisterServiceDto userToRegisterServiceDto) {
        String email = AllowedEmail.normalize(userToRegisterServiceDto.email());

        if (allowedEmailRepository.findByEmail(email).isEmpty()) {
            throw new EmailNotAllowedException(
                    "Email is not allowed to register; email=" + email
            );
        }

        if (userRepository.findByEmail(email).isPresent()) {
            throw new EntityAlreadyExistsException(
                    "User with this email already exists; email=" + email
            );
        }

        userRepository.persist(
                User.builder()
                .email(email)
                .password(BcryptUtil.bcryptHash(userToRegisterServiceDto.password()))
                .role(User.Role.USER)
                .build()
        );
    }

    /**
     * Changes the password of the user. Other sessions of the user end: they may belong to someone who knows the old
     * password
     *
     * @param sessionId the session of the request, which stays; {@code null} ends every session
     * @throws WrongPasswordException if the current password is wrong
     */
    @Transactional
    public void changePassword(UUID userId, UUID sessionId, PasswordChangeServiceDto passwordChangeServiceDto) {
        User userToUpdate = userRepository.findById(userId);

        if (userToUpdate == null) {
            throw new EntityNotFoundException("User is not found; id=" + userId);
        }

        if (!BcryptUtil.matches(passwordChangeServiceDto.currentPassword(), userToUpdate.getPassword())) {
            throw new WrongPasswordException("Current password is wrong; userId=" + userId);
        }

        userToUpdate.setPassword(BcryptUtil.bcryptHash(passwordChangeServiceDto.newPassword()));

        userRepository.persist(userToUpdate);
        authService.logoutOtherSessions(userId, sessionId);
    }
}
