package team.anonyms.dv01.authservice.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.SetArgs;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import team.anonyms.dv01.authservice.entity.Session;

import java.util.UUID;

import static team.anonyms.dv01.authservice.Constants.SESSION_TTL;

@RequiredArgsConstructor
@ApplicationScoped
public class SessionRepository implements PanacheRepositoryBase<Session, UUID> {
    private final RedisDataSource redisDataSource;

    public void persistToRedis(Session session) {
        redisDataSource.value(UUID.class).set(
                session.getUser().getId().toString(),
                session.getId(),
                new SetArgs().ex(SESSION_TTL)
        );
    }
}
