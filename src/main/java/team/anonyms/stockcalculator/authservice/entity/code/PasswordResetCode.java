package team.anonyms.stockcalculator.authservice.entity.code;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SuperBuilder
@Entity
@Table(name = "password_reset_codes")
public class PasswordResetCode extends VerificationCode {
}
