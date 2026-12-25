# QaChecker

Local-first QA checker: **Spring Boot 3 + Playwright Java + PostgreSQL + AI-чеклист**.

Кидишь URL или .html-файл — приложение открывает страницу в Chromium, снимает
ARIA-снапшот, прогоняет детерминированные аудит-правила (без ИИ) и собирает чек-лист.
Фаза 2 — генерация проверок через OpenAI-совместимый API (локальный Qwen),
фаза 3 — прогон чек-листа с кэшированием успешных шагов (REPLAY без ИИ).

## Стек

| Компонент | Версия |
|---|---|
| Java | 21 (Temurin) |
| Spring Boot | 3.5.16 (web, jdbc, thymeleaf, flyway, validation) |
| Playwright Java | 1.66.1 (Chromium) |
| PostgreSQL | 16 (7 таблиц, JSONB под логи/деревья) |

Артефакты (скриншоты, загруженный .html) лежат на диске в `artifacts/`,
в БД — только относительные пути и SHA-256 исходника.

## Запуск

```bash
# 1. браузер Playwright (один раз)
mvn exec:java -Dexec.args="install chromium"

# 2. приложение (PostgreSQL: БД qachecker, пользователь qa/qa)
mvn spring-boot:run
# → http://localhost:8080
```

Переменные окружения (все опциональны):
`QACHECKER_DB_URL`, `QACHECKER_DB_USER`, `QACHECKER_DB_PASSWORD`,
`QACHECKER_ARTIFACTS_DIR`, `PLAYWRIGHT_BROWSERS_PATH`.

## REST API

| Метод | Путь | Описание |
|---|---|---|
| POST | `/api/targets` | создать цель: JSON `{"url": ...}` или multipart `file` (.html) |
| GET | `/api/targets` | список целей |
| GET | `/api/targets/{id}` | карточка цели |
| POST | `/api/targets/{id}/scan` | скан: снапшот + аудит + пересборка AUTO-чеклиста |
| GET | `/api/targets/{id}/checklist` | чек-лист цели |
| POST | `/api/targets/{id}/checklist` | добавить USER-пункт |
| PATCH | `/api/checklist-items/{itemId}` | точечная правка (enabled/title/expected) |
| DELETE | `/api/checklist-items/{itemId}` | удалить пункт |
| GET | `/artifacts/**` | отдача артефактов (скриншоты, html) |

Ошибки — `ProblemDetail` (RFC 9457).

## Модули (package-by-feature)

`target` — приём URL/.html + SHA-256 дедупликация · `browser` — фасад Playwright,
JS-коллектор DOM/ARIA с рефами · `audit` — 7 детерминированных правил (strategy) ·
`checklist` — CRUD + регенерация AUTO · `scan` — оркестрация и снапшоты ·
`api` — REST + ProblemDetail · `ui` — Thymeleaf-формы · `config` — настройки и
раздача артефактов · `runner`/`llm`/`report` — в roadmap.

## Roadmap

- [x] **Месяц 1** — цели, скан, аудит-правила, чек-лист, UI, REST
- [ ] **Runner** — очередь (1 браузер), SSE-прогресс, отмена, восстановление
      RUNNING → INTERRUPTED
- [ ] **Месяц 2** — LLM-генерация чек-листа (Qwen), кэш шагов, REPLAY-прогон
- [ ] **Месяц 3** — сравнение прогонов, экспорт, docker-compose