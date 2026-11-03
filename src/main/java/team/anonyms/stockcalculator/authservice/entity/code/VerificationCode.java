package team.anonyms.stockcalculator.authservice.entity.code;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

import team.anonyms.stockcalculator.authservice.entity.User;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SuperBuilder
@MappedSuperclass
public abstract class VerificationCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Size(min = 6, max = 6)
    @NotBlank
    private String code;

    @NotNull
    private Instant expiration;

    @OneToOne(optional = false)
    @NotNull
    private User user;
}