package team.anonyms.stockcalculator.authservice.exception;

/**
 * The email is not among the ones an administrator has allowed to register with
 */
public class EmailNotAllowedException extends RuntimeException {
    public EmailNotAllowedException(String message) {
        super(message);
    }
}
