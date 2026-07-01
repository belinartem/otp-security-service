# OTP Security Service

Backend-приложение для генерации, отправки и проверки временных OTP-кодов подтверждения операций.

Проект выполнен по ТЗ Promo IT: регистрация пользователей, токенная аутентификация, роли `ADMIN` и `USER`, настройка OTP-кодов, генерация/валидация кодов и отправка через Email, SMS/SMPP, Telegram или сохранение в файл.

## Стек

- Java 21
- Spring Boot / Spring MVC
- Maven
- PostgreSQL 17
- JDBC / JdbcTemplate
- JWT без сторонней security-библиотеки
- Angus Mail для SMTP
- jSMPP для SMPP-эмулятора
- Telegram Bot API через Java HttpClient
- SLF4J / Logback для логирования

## Структура проекта

```text
src/main/java/ru/promo/otp
├── config          # настройки MVC и интерсепторов
├── controller      # HTTP API
├── dao             # JDBC-запросы к PostgreSQL
├── dto             # request/response DTO
├── exception       # обработка ошибок API
├── model           # доменные модели и enum
├── security        # JWT, авторизация, текущий пользователь
└── service         # бизнес-логика и каналы уведомлений
```

## Быстрый запуск

### 1. Запустить PostgreSQL 17

```bash
docker compose up -d
```

База будет доступна на:

```text
jdbc:postgresql://localhost:5432/otp_db
user: otp_user
password: otp_password
```

### 2. Запустить приложение

```bash
mvn spring-boot:run
```

При старте приложение создаст таблицы из `src/main/resources/schema.sql`.

## Настройки

Основные настройки находятся в:

```text
src/main/resources/application.properties
```

Важные параметры:

```properties
app.jwt.secret=change-this-secret-key-to-a-long-random-value
app.jwt.ttl-minutes=60
app.otp.expiration-check-rate-ms=60000
app.file.otp-path=otp_codes.txt
```

## API

### Регистрация пользователя

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "login": "admin",
  "password": "123456",
  "role": "ADMIN",
  "email": "admin@example.com",
  "phone": "79990000000",
  "telegramChatId": "123456789"
}
```

Второго администратора зарегистрировать нельзя.

### Логин

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "login": "admin",
  "password": "123456"
}
```

Ответ:

```json
{
  "token": "eyJhbGciOiJIUzI1Ni..."
}
```

Далее токен нужно передавать в заголовке:

```http
Authorization: Bearer <token>
```

## API администратора

Доступно только пользователю с ролью `ADMIN`.

### Получить конфигурацию OTP

```http
GET /api/admin/otp-config
```

### Изменить конфигурацию OTP

```http
PUT /api/admin/otp-config
Content-Type: application/json
Authorization: Bearer <admin_token>
```

```json
{
  "codeLength": 6,
  "ttlSeconds": 300
}
```

### Получить список пользователей

```http
GET /api/admin/users
Authorization: Bearer <admin_token>
```

Возвращаются только обычные пользователи, без администраторов.

### Удалить пользователя

```http
DELETE /api/admin/users/2
Authorization: Bearer <admin_token>
```

При удалении пользователя его OTP-коды удаляются автоматически через `ON DELETE CASCADE`.

## API пользователя

Доступно только пользователю с ролью `USER`.

### Генерация OTP-кода

```http
POST /api/user/otp/generate
Content-Type: application/json
Authorization: Bearer <user_token>
```

```json
{
  "operationId": "PAYMENT_123",
  "channel": "FILE"
}
```

Доступные каналы:

- `FILE`
- `EMAIL`
- `SMS`
- `TELEGRAM`

Можно указать `destination`, если нужно отправить код не на контакт из профиля:

```json
{
  "operationId": "PAYMENT_123",
  "channel": "EMAIL",
  "destination": "user@example.com"
}
```

### Валидация OTP-кода

```http
POST /api/user/otp/validate
Content-Type: application/json
Authorization: Bearer <user_token>
```

```json
{
  "operationId": "PAYMENT_123",
  "code": "123456"
}
```

При успешной проверке код получает статус `USED`. Если срок действия прошёл, код получает статус `EXPIRED`.

## Каналы отправки OTP

### FILE

Код сохраняется в файл в корне проекта:

```text
otp_codes.txt
```

Этот канал удобнее всего использовать для первой проверки проекта.

### EMAIL

Для отправки по SMTP заполните настройки:

```properties
app.email.username=your_email@example.com
app.email.password=your_email_password
app.email.from=your_email@example.com
app.email.smtp.host=smtp.example.com
app.email.smtp.port=587
app.email.smtp.auth=true
app.email.smtp.starttls.enable=true
```

### SMS / SMPP

Запустите SMPP-эмулятор, например SMPPsim, и укажите параметры:

```properties
app.smpp.host=localhost
app.smpp.port=2775
app.smpp.system-id=smppclient1
app.smpp.password=password
app.smpp.system-type=OTP
app.smpp.source-addr=OTPService
```

### Telegram

1. Создайте бота через `@BotFather`.
2. Получите токен.
3. Напишите боту любое сообщение.
4. Откройте URL:

```text
https://api.telegram.org/bot<YOUR_BOT_TOKEN>/getUpdates
```

5. Возьмите `chat.id` и сохраните его в профиле пользователя как `telegramChatId` или передавайте в `destination`.

Настройки:

```properties
app.telegram.bot-token=YOUR_BOT_TOKEN
app.telegram.api-url=https://api.telegram.org
```

## Логирование

В проекте логируются:

- каждый HTTP-запрос;
- статус ответа;
- время выполнения запроса;
- регистрация и логин;
- генерация OTP;
- успешная и неуспешная проверка OTP;
- отправка кодов через каналы;
- ошибки API.

## Проверка сценария

### 1. Зарегистрировать админа

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"123456","role":"ADMIN"}'
```

### 2. Зарегистрировать пользователя

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"user1","password":"123456","role":"USER","email":"user@example.com","phone":"79990000000","telegramChatId":"123456789"}'
```

### 3. Залогиниться пользователем

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"user1","password":"123456"}'
```

### 4. Сгенерировать код в файл

```bash
curl -X POST http://localhost:8080/api/user/otp/generate \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <user_token>" \
  -d '{"operationId":"PAYMENT_123","channel":"FILE"}'
```

### 5. Взять код из `otp_codes.txt` и проверить

```bash
curl -X POST http://localhost:8080/api/user/otp/validate \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <user_token>" \
  -d '{"operationId":"PAYMENT_123","code":"123456"}'
```

## Что реализовано по критериям

- Структура controller/service/dao.
- Maven-сборка.
- Регистрация, логин, генерация и проверка OTP.
- Роли `ADMIN` и `USER`.
- API на Spring MVC.
- Логирование всех запросов.
- Email-отправка через SMTP.
- SMS-отправка через SMPP-эмулятор.
- Telegram-отправка через Bot API.
- Сохранение OTP-кодов в файл.
- JWT-аутентификация и авторизация.
- Фоновое обновление просроченных кодов в статус `EXPIRED`.
