package team.anonyms.stockcalculator.authservice.repository;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.value.SetArgs;
import io.quarkus.redis.datasource.value.ValueCommands;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import team.anonyms.stockcalculator.authservice.Constants;
import team.anonyms.stockcalculator.authservice.entity.Session;
import team.anonyms.stockcalculator.authservice.entity.User;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionRepositoryTest {

    @Test
    void storesSessionIdAsKeyAndUserIdAsValueWithConfiguredTtl() {
        RedisDataSource redisDataSource = Mockito.mock(RedisDataSource.class);
        @SuppressWarnings("unchecked")
        ValueCommands<String, UUID> valueCommands = Mockito.mock(ValueCommands.class);
        Mockito.when(redisDataSource.value(UUID.class)).thenReturn(valueCommands);
        SessionRepository repository = new SessionRepository(redisDataSource);
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Session session = Session.builder()
                .id(sessionId)
                .user(User.builder().id(userId).build())
                .build();

        repository.persistToRedis(session);

        ArgumentCaptor<SetArgs> argsCaptor = ArgumentCaptor.forClass(SetArgs.class);
        Mockito.verify(valueCommands).set(
                Mockito.eq(sessionId.toString()), Mockito.eq(userId), argsCaptor.capture()
        );
        List<Object> redisArguments = argsCaptor.getValue().toArgs();
        assertEquals("EX", redisArguments.get(0).toString());
        assertEquals(Long.toString(Constants.SESSION_TTL.toSeconds()),
                redisArguments.get(1).toString());
    }

    @Test
    void deletesSessionKeyFromRedis() {
        RedisDataSource redisDataSource = Mockito.mock(RedisDataSource.class);
        @SuppressWarnings("unchecked")
        KeyCommands<String> keyCommands = Mockito.mock(KeyCommands.class);
        Mockito.when(redisDataSource.key()).thenReturn(keyCommands);
        SessionRepository repository = new SessionRepository(redisDataSource);
        UUID sessionId = UUID.randomUUID();

        repository.deleteFromRedis(sessionId);

        Mockito.verify(keyCommands).del(sessionId.toString());
    }
}
