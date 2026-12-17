# Auth service

Сервис авторизации DV01 Calc. Он регистрирует пользователей, проверяет пароль при входе, создаёт и завершает сессии,
меняет пароль и отдаёт данные текущего пользователя. Зарегистрироваться можно только с email, который разрешил
администратор (роль `ADMIN`): администраторы ведут этот список. Пароли хранятся в виде bcrypt-хэшей, сессия живёт 7
дней.

## Место в архитектуре

- Запросы приходят только через API gateway. Gateway проверяет сессию и передаёт ID пользователя в заголовке
  `X-User-Id`, а при выходе ещё и ID сессии в `X-Session-Id`.
- Сессии хранятся в PostgreSQL и в Redis. Gateway читает их из того же Redis (`auth-redis` в `docker-compose.yaml`
  репозитория documentation), поэтому у auth service и gateway должен быть общий Redis.
- Своя база PostgreSQL: `users`, `allowed_emails`, `sessions`, `password_reset_codes`. Схему создаёт Flyway
  (`src/main/resources/db/migration`).
- С Kafka и с другими сервисами auth service не связан.

Схема всего проекта — в README репозитория
[documentation](https://gitlab.com/team-anonyms/dv01-calculation-module/documentation).

## API

Пути сервиса начинаются с `/api/v1`. Frontend вызывает их через gateway по другим путям, например `/api/v1/auth/login`
(таблица маршрутов — в README api-gateway). Документация — Swagger UI на `/q/swagger-ui`.

| Метод и путь | Что делает |
|---|---|
| `POST /user` | регистрация: email из списка разрешённых, пароль от 8 до 128 символов |
| `POST /auth` | вход: создаёт сессию и ставит cookie `session` |
| `POST /auth/logout` | выход: завершает сессию и удаляет cookie |
| `GET /user` | текущий пользователь: ID, email и роль |
| `PUT /user/password` | смена пароля, после неё другие сессии пользователя завершаются |
| `GET /admin/allowed-email`, `POST /admin/allowed-email`, `DELETE /admin/allowed-email/{id}` | список разрешённых email, только для администраторов |

Ошибки приходят в JSON `{"message": "...", "probableSolution": "..."}`:
- 400 — неверный ввод; сообщение называет каждое поле, например `Request is not valid: email must be a valid email,
  e.g. name@example.com`;
- 401 — неверный email или пароль;
- 403 — email не разрешён, неверный текущий пароль или нет роли администратора;
- 409 — аккаунт или разрешённый email уже есть.

## Локальный запуск

Нужны JDK 25, Maven 3.9 и Docker.

1. Запустите базу и Redis из репозитория documentation (как заполнить его `.env` — в его README):
   ```bash
   docker compose up -d auth-db auth-redis
   ```
2. Создайте в корне этого репозитория файл `.env`: Quarkus читает его при запуске, а git его игнорирует.
   ```properties
   QUARKUS_HTTP_PORT=8081
   POSTGRES_URL=jdbc:postgresql://localhost:5440/postgres
   POSTGRES_USER=postgres
   POSTGRES_PASSWORD=admin
   REDIS_URL=redis://localhost:6390
   REDIS_PASSWORD=admin
   ```
   Пароли должны совпадать с `.env` репозитория documentation (по умолчанию `admin`). Порт 8081 — адрес auth service,
   который gateway в dev-режиме использует по умолчанию.
3. Запустите сервис в dev-режиме, он подхватывает изменения кода без перезапуска:
   ```bash
   mvn quarkus:dev
   ```
   При первом запуске Flyway создаст таблицы. Swagger UI — http://localhost:8081/q/swagger-ui.
4. Для входа в приложение нужен администратор: его создаёт `./seed.sh` репозитория documentation. Администратор
   разрешает email, с которыми регистрируются остальные пользователи.

## Тесты

```bash
mvn test
```

Тестам не нужен Docker: база в них — H2 в памяти, а Redis подменяется моками.

## CI/CD

`.gitlab-ci.yml`:
- на merge request и на `main` запускаются тесты;
- на `main` собирается нативный образ (Mandrel) и публикуется в Docker Hub как
  `kekishev/stock-calculator-auth-service:latest`;
- затем на сервере выполняются `docker compose pull auth-service` и `docker compose up -d --no-deps auth-service`.

Переменные GitLab для пайплайна описаны в README репозитория documentation.
