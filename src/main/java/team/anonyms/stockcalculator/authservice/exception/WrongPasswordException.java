package team.anonyms.stockcalculator.authservice.exception;

/**
 * The password a user has entered to confirm an action, e.g. a change of the password, is wrong
 */
public class WrongPasswordException extends RuntimeException {
    public WrongPasswordException(String message) {
        super(message);
    }
}
