# OTP Backend Service

Сервис защиты операций с помощью одноразовых кодов подтверждения (OTP).

## 🎯 Функционал

- Регистрация и аутентификация пользователей (роль: USER / ADMIN);
- JWT-токены с ограниченным сроком действия;
- Генерация и валидация OTP-кодов с настраиваемой длиной и TTL;
- 4 канала доставки кода:
    - Email (SMTP);
    - SMS (через локальный эмулятор);
    - Telegram Bot API;
    - Сохранение в файл `otp_codes.log`;
- Админ-панель: управление пользователями и настройками OTP;
- Фоновая задача: автоматическое проставление статуса `EXPIRED`;
- Логирование всех операций.

## 🛠️ Технологии

- Java 17;
- PostgreSQL 17 + JDBC + HikariCP;
- com.sun.net.httpserver (HTTP-сервер);
- Gradle (сборка);
- SLF4J + slf4j-simple (логирование);
- JJWT (токены), BCrypt (пароли), Jakarta Mail (email).

## 🚀 Быстрый запуск

### 1. Требования
- Java 17+: `java -version`;
- Docker (для PostgreSQL): `docker --version`;
- Gradle 8.5+ (или использовать wrapper `./gradlew`).

### 2. Запуск PostgreSQL (Docker)
```bash
docker run -d --name otp-postgres \
  -e POSTGRES_USER=otp \
  -e POSTGRES_PASSWORD=otp_pass \
  -e POSTGRES_DB=otp_db \
  -p 5432:5432 \
  postgres:17
```

### 3. Инициализация БД
```bash
psql -h localhost -U otp -d otp_db -f src/main/resources/schema.sql
```

### 4. Настройка `.env`
```bash
# Обязательно (секреты):
DB_PASSWORD=otp_pass
JWT_SECRET=твоя_случайная_строка_32+_символа
EMAIL_PASSWORD=пароль_приложения_gmail
TG_BOT_TOKEN=токен_от_BotFather
TG_CHAT_ID=твой_chat_id

# Опционально (можно не менять):
DB_URL=jdbc:postgresql://localhost:5432/otp_db
DB_USER=otp
SERVER_PORT=8080
```
Как получить TG_CHAT_ID:
- Напиши своему боту любое сообщение;
- Открой: `https://api.telegram.org/bot<TOKEN>/getUpdates`;
- Скопируй "id" из раздела "chat".

### 5. Запуск
```bash
./gradlew run --no-daemon
```

## 🧪 Тестирование
### Регистрация и вход


```bash
# Регистрация пользователя
curl -X POST http://localhost:8080/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"pass123456","role":"USER"}'

# Регистрация админа (первый админ создаётся успешно)
curl -X POST http://localhost:8080/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123456","role":"ADMIN"}'

# Второй админ НЕ создастся (ограничение системы)
curl -X POST http://localhost:8080/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin2","password":"pass123456","role":"ADMIN"}'

# Логин → получаем токен
curl -X POST http://localhost:8080/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"pass123456"}'
# Сохрани токен из ответа: export TOKEN="..."
```
**Генерация и проверка OTP**
```bash
# Генерация кода (сохранение в файл)
curl -X POST http://localhost:8080/otp/generate \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"operationId":"op-001","channel":"file"}'

# Посмотреть код
cat otp_codes.log

# Валидация (подставь код из файла)
curl -X POST http://localhost:8080/otp/validate \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"operationId":"op-001","code":"123456"}'
```

**Админ-панель**
```bash
# Логин как админ
curl -X POST http://localhost:8080/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123456"}'
# export ADMIN_TOKEN="..."

# Получить конфигурацию
curl -X GET http://localhost:8080/admin/config \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Изменить настройки (длина кода=8, время жизни=10 минут)
curl -X PUT http://localhost:8080/admin/config \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"codeLength":8,"ttlSeconds":600}'

# Список пользователей
curl -X GET http://localhost:8080/admin/users \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Удалить пользователя
curl -X DELETE http://localhost:8080/admin/users/1 \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

### Тестирование каналов отправки
**Email (требуется Gmail + App Password)**
```bash
curl -X POST http://localhost:8080/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"email-test","channel":"email","target":"твои_почта@gmail.com"}'
```

**SMS (эмулятор)**
```bash
curl -X POST http://localhost:8080/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"sms-test","channel":"sms","target":"+79991234567"}'
# Смотри логи приложения: ищи "📱 [EMU] To: +79991234567"
```

**Telegram (требуется бот и chat_id)**
```bash
curl -X POST http://localhost:8080/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"tg-test","channel":"telegram","target":"$TG_CHAT_ID"}'
# Код придёт в чат с ботом
```

**Файл**
```bash
curl -X POST http://localhost:8080/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"file-test","channel":"file"}'
cat otp_codes.log
```

## 📁 Структура проекта
```
src/main/java/com/otp/
├── App.java              # Точка входа
├── db/                   # JDBC-репозитории
├── auth/                 # Регистрация, логин, JWT
├── api/                  # HTTP-контроллеры
├── service/              # OTP-логика и отправка кодов
├── model/                # Сущности (User, OtpCode)
└── util/                 # Утилиты (.env, планировщик)
```
## 🔐 Безопасность
- Пароли → BCrypt
- OTP-коды → хэшируются перед сохранением
- JWT → подписываются секретным ключом
