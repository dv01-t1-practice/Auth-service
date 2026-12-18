package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.SetArgs;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import team.anonyms.stockcalculator.authservice.entity.Session;

import java.util.UUID;

import static team.anonyms.stockcalculator.authservice.Constants.SESSION_TTL;

@RequiredArgsConstructor
@ApplicationScoped
public class SessionRepository implements PanacheRepositoryBase<Session, UUID> {
    private final RedisDataSource redisDataSource;

    public void persistToRedis(Session session) {
        redisDataSource.value(UUID.class).set(
                session.getId().toString(),
                session.getUser().getId(),
                new SetArgs().ex(SESSION_TTL)
        );
    }

    /**
     * The gateway looks for sessions only in Redis, so a session deleted from it ends: its cookie gets 401
     */
    public void deleteFromRedis(UUID sessionId) {
        redisDataSource.key().del(sessionId.toString());
    }
}
