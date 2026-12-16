package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import team.anonyms.stockcalculator.authservice.entity.AllowedEmail;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class AllowedEmailRepository implements PanacheRepositoryBase<AllowedEmail, UUID> {
    /**
     * @param email normalized, see {@link AllowedEmail#normalize(String)}
     */
    public Optional<AllowedEmail> findByEmail(String email) {
        return find("email", email).firstResultOptional();
    }

    /**
     * @return every allowed email, the latest allowed first
     */
    public List<AllowedEmail> listLatestFirst() {
        return listAll(Sort.descending("createdAt").and("email"));
    }
}
