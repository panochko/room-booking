# Модель угроз и проверка

## Что было
В API не было аутентификации: любой мог управлять комнатами, читать все брони с email авторов и отменять
чужие брони, перебирая id. Email автора брался из тела запроса, то есть его можно было подставить любой.

## STRIDE
| Угроза | Пример | Защита | Проверка (SecurityIT) |
|---|---|---|---|
| Spoofing | бронь от чужого имени, поддельный токен | автор берётся из подписанного JWT | forgedTokenIsRejected |
| Spoofing | подбор пароля | BCrypt, блокировка после 5 неудач за 15 минут | passwordGuessingIsThrottled |
| Tampering | отмена чужой брони (IDOR) | проверка владельца | userCannotReadOrCancelForeignBooking |
| Information disclosure | чужие email в поиске | фильтр по владельцу на сервере | searchNeverLeaksForeignBookings |
| Elevation of privilege | пользователь меняет комнаты | роль ADMIN | userCannotManageRooms |
| Information disclosure | пароли в репозитории | секреты из переменных окружения | |
| Elevation of privilege | root в контейнере | отдельный пользователь в Dockerfile | Semgrep |

## Semgrep (правила java, dockerfile, docker-compose из semgrep-rules)
До: 3 находки (запуск от root и два незакреплённых базовых образа). После: 2 (образы не закреплены по digest, принято).
Отсутствие авторизации Semgrep не обнаружил: такие ошибки логики найдены ручным разбором.

## Остаточные риски
- Email при регистрации не подтверждается.
- Счётчик попыток хранится в памяти одного экземпляра; перебор с разных IP он не останавливает.
- Нельзя отозвать выданный токен до истечения 30 минут.
- Нет TLS: нужен reverse proxy.
- DAST (OWASP ZAP) и проверка зависимостей не проводились.
