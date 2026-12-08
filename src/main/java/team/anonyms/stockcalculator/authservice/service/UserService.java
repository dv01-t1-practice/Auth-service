package team.anonyms.stockcalculator.authservice.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.dto.service.user.PasswordChangeServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserServiceDto;
import team.anonyms.stockcalculator.authservice.dto.service.user.UserToRegisterServiceDto;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.exception.EntityAlreadyExistsException;
import team.anonyms.stockcalculator.authservice.exception.WrongPasswordException;
import team.anonyms.stockcalculator.authservice.repository.EmailCodeRepository;
import team.anonyms.stockcalculator.authservice.repository.UserRepository;

import java.util.UUID;


@RequiredArgsConstructor
@ApplicationScoped
public class UserService {
    private final UserRepository userRepository;
    private final EmailCodeRepository emailCodeRepository;
    private final AuthService authService;

    public UserServiceDto me(UUID userId) {
        User user = userRepository.findById(userId);

        if (user == null) {
            throw new EntityNotFoundException("User is not found; id=" + userId);
        }

        return new UserServiceDto(user.getId(), user.getEmail(), user.getIsVerified());
    }

    @Transactional
    public void register(UserToRegisterServiceDto userToRegisterServiceDto) {
        if (userRepository.findByEmail(userToRegisterServiceDto.email()).isPresent()) {
            throw new EntityAlreadyExistsException(
                    "User with this email already exists; email=" + userToRegisterServiceDto.email()
            );
        }

        userRepository.persist(
                User.builder()
                .email(userToRegisterServiceDto.email())
                .password(BcryptUtil.bcryptHash(userToRegisterServiceDto.password()))
                .isVerified(false)
                .build()
        );
    }

    @Transactional
    public void update(UUID userId, String email) {
        User userToUpdate = userRepository.findById(userId);

        if (userToUpdate == null) {
            throw new EntityNotFoundException("User is not found; id=" + email);
        }

        if (userRepository.findByEmail(email).isPresent()) {
            throw new EntityAlreadyExistsException("User with this email already exists; email=" + email);
        }

        userToUpdate.setEmail(email);
        userToUpdate.setIsVerified(false);

        userRepository.persist(userToUpdate);
        // A code sent to the previous email must not verify the new one
        emailCodeRepository.delete("user", userToUpdate);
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