package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import team.anonyms.stockcalculator.authservice.entity.User;
import team.anonyms.stockcalculator.authservice.entity.code.EmailCode;

@ApplicationScoped
public class EmailCodeRepository implements PanacheRepositoryBase<EmailCode, Long> {
    public EmailCode findByUser(User user) {
        return find("user", user).firstResult();
    }
}