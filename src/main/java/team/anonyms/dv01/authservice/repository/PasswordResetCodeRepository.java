package team.anonyms.dv01.authservice.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import team.anonyms.dv01.authservice.entity.code.PasswordResetCode;

@ApplicationScoped
public class PasswordResetCodeRepository implements PanacheRepositoryBase<PasswordResetCode, Long> {
}