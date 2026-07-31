# PLAYBOOK — libraryhtn (Home Library Backend)

Версия: **v1**  
Репозиторий: [anchoras/libraryhtn](https://github.com/anchoras/libraryhtn)

Этот файл — рабочий регламент поставки фич с агентами в Cursor (Copilot → loop).  
Issues описывают *что* делать; playbook — *как*.

---

## Контракт (учебная цель)

За 8–12 недель (1–2 ч/день, 4–6 дней/нед.) в Copilot-режиме вести **одну бизнес-фичу end-to-end** через локальный мультиагентный loop так, чтобы:

1. было понятно, **куда в слоистой архитектуре** вносить изменения;
2. loop работал **ежедневно без ручного пинга**;
3. результат фичи = **API + миграция + тесты (Testcontainers) + docs + changelog + rollback notes**;
4. от идеи до готового PR — **≤ 4–6 часов**.

Цель через ~3 месяца: **strong middle+** (практика + умение объяснить процесс на собеседовании).

---

## Контекст проекта

| Параметр | Значение |
|----------|----------|
| Архитектура | 1 сервис, слои `controller → service → repository` |
| Stack | Java, Spring Boot, PostgreSQL, Liquibase, GitHub |
| API docs | [`docs/API.md`](docs/API.md) |
| Трекер | GitHub Issues |
| Тесты / CI | пока минимальные / нет — сначала локальный контур |
| Loop | локально в Cursor, ежедневно |
| Режим старта | рекомендации + автогенерация PR; merge — вручную |

---

### TDD «задним числом»

К уже написанному коду TDD не применяют. Делают **characterization tests** (фиксируют поведение), а **TDD** — только для нового (tags и дальше).

---

## Backlog

Источники правды:
- **Issues** (текст, labels, DoD): https://github.com/anchoras/libraryhtn/issues  
- **GitHub Project** (очередь): поля **Status** (`Todo` / `In Progress` / …) и **Priority** (`Highest` → `High` → `Normal` → `Low` → `Lowest`)

`Priority` и `Status` — поля **Project**, не labels issue. Обычный `gh issue list` / `gh label list` их **не показывают**. Смотреть очередь в UI Project или через Project API (`gh project …`; для CLI нужна scope `read:project` / `project`).

В начале сессии/loop:
1. Взять open items из Project.
2. Предпочтение: уже `In Progress`, иначе высший `Priority` среди `Todo`.
3. При равном Priority — по дате создания начиная с самого старшего.

---

## Роли агентов

| Роль | Задача |
|------|--------|
| **Explorer** | Найти точки расширения под фичу |
| **Planner** | Diff-план: файлы, миграция, тесты, rollback |
| **Implementer** | Малые итерации по TDD |
| **Tester** | Testcontainers, красный → зелёный |
| **Reviewer** | Риски, регрессии, checklist DoD |
| **Scribe** | Docs, changelog, rollback notes |

В одном чате роли можно менять явно: «сейчас ты Explorer…».

---

## Definition of Done

В playbook — только **общий минимум** для любого merge.  
Детальный acceptance criteria (эндпоинты, схема БД, краевые кейсы) живут **в теле GitHub Issue** чеклистом — не в отдельном файле на каждую задачу (иначе снова два источника правды).

**Базовый DoD (всегда):**
- [ ] Критерии из issue выполнены
- [ ] Тесты по типу задачи зелёные (characterization или TDD + Testcontainers)
- [ ] Docs обновлены, если менялся публичный контракт (`docs/API.md`)
- [ ] Changelog + rollback notes, если была миграция / breaking change
- [ ] PR создан; merge — вручную владельцем

**Playbook правим**, только если меняется сам базовый DoD (новый обязательный артефакт, другой тестовый контур и т.п.).

---

## Workflow одной фичи (цель 4–6 ч)

1. **Explore (20–40 мин)** — точки расширения под issue (DTO/entity/SQL/…).
2. **Plan (20–30 мин)** — список файлов + порядок шагов + риски; уточнить DoD в issue при дырах.
3. **Characterize (30–60 мин)** — тесты на текущее поведение (если трогаем legacy и покрытия ещё нет).
4. **TDD-цикл (2–3 ч)** — красный тест на новый контракт → минимальный код → зелёный → рефакторинг → миграция → service/repo → API.
5. **Review + docs (30–45 мин)** — Reviewer + Scribe.
6. **PR (15–30 мин)** — автогенерация через `gh`, approve/merge вручную.

Типичные точки расширения в этом репо:  
`controller` / `dto` → `service` → `mapper` → `entity` → `repository` (+ SQL) → `db/changelog` → `docs/API.md` → тесты.

---

## Loop-сценарии

- **Loop Delivery** (по событию / по запросу): следующий шаг по текущей фиче; старт с «следуй `PLAYBOOK.md`, issue #N».
- **Loop Daily Tech Debt** (ежедневно): 3–5 кандидатов → новые GitHub Issues (файл, проблема, приоритет, оценка).
- Позже: **Loop Test Gaps** — пробелы покрытия после tags.

---

## Guardrails

- **Merge только вручную.** Push и открытие PR — автоматически (см. ниже).
- Агенту запрещено: **force-push**, очистка/wipe БД, изменение секретов.
- Один atom за итерацию (не «миграция + API + большой рефакторинг» сразу).
- Новое — только через TDD; legacy — через characterization, не переписывать под TDD задним числом.
- После локально зелёного DoD по issue: агент **сам коммитит**, **пушит** ветку и **открывает PR** (`gh pr create`, в описании `Fixes #<n>`). Ждать отдельной просьбы «закоммить/открой PR» не нужно.
- Коммит/PR не делать, если тесты красные, DoD issue не закрыт по сути, или в diff есть секреты.

---

## Docker (Testcontainers / integration)

Перед любым прогоном Testcontainers / `./gradlew test` (и аналогов):

1. Проверить: `docker info` успешен.
2. Если нет — на Windows запустить Docker Desktop (`%ProgramFiles%\Docker\Docker\Docker Desktop.exe` или `scripts/ensure-docker.ps1`) и дождаться готовности (poll `docker info`, таймаут ~3 мин).
3. Если Docker недоступен после ожидания — остановиться и сообщить; не считать issue done.

Не считать «Docker уже был запущен в прошлой сессии» достаточным — проверять каждый раз перед тестами.

---

## Git: ветки и коммиты

Источник правды для агентов и людей. Детали задачи — в GitHub Issue; здесь только именование.

### Ветки

Перед новой веткой по issue:
1. `git checkout main`
2. `git pull origin main` (или `git fetch origin` + fast-forward)
3. `git checkout -b feature/htn-<n>[-slug]`
   Не ветвиться от устаревшего локального `main` и не от другой feature-ветки.

- От `main`: `feature/htn-<issue-number>[-short-slug]`
- `short-slug`: латиница, kebab-case, опционально (смысл за 2–4 слова)
- Одна ветка ≈ один issue; не смешивать несвязанные задачи

Примеры:
- `feature/htn-9`
- `feature/htn-9-characterization-tests`
- `feature/htn-10-tags-m2m`

Не использовать: `htn-9` без префикса `feature/`, ветки без номера issue, случайные имена.

### Коммиты и PR

- Формат коммита: `feature/htn-<n>: <что сделано>`
- Язык: русский; одно предложение; стиль как в истории репо
- Один логический atom на коммит
- Title PR — в том же шаблоне; body: Summary + Test plan + `Fixes #<n>`
- **Автоматически** после зелёных тестов и выполнения DoD issue: `git add` → `git commit` → `git push -u origin HEAD` → `gh pr create`
- Запрещено: `force-push` в `main`, rewrite чужой истории

Примеры:
- `feature/htn-9: добавляет characterization-тесты API книг`
- `feature/htn-10: меняет tags на string[] и M2M`

---

## Rollback strategy (шаблон)

1. Откатить PR / `git revert`.
2. Откатить миграцию Liquibase (rollback changeset или ручной SQL).
3. Проверить, что API снова соответствует прежнему контракту (если breaking — явно задокументировать окно несовместимости).

---

## Changelog (шаблон записи)

- Источник: файл `CHANGELOG.md` в корне (создать при первой записи, требующей changelog по DoD) **или** секция в описании PR — выбрать один способ и не дублировать.
- Писать коротко: что изменилось для клиента/схемы, id миграции (если была), как откатить.
- Конкретные формулировки — в PR/issue; в playbook примеры фич не держим.
- Типовые заголовки секции: `Changed` / `Added` / `Fixed` / `Migration` / `Rollback` (не все обязательны).

---

## План на 8–12 недель

| Недели | Фокус |
|--------|--------|
| 1–2 | Playbook в деле: Explorer+Planner; characterization текущего API; первый daily loop |
| 3–4 | TDD-фича tags end-to-end + PR ≤ 4–6 ч |
| 5–6 | Расширение integration-покрытия; стабилизация loop без ручного пинга |
| 7–8 | Полуавтономия (агент чаще пишет код, ты approve); подготовка к CI |
| 9–12 | 2-я фича быстрее; mock-собесы: фича в слоях, TDD vs characterization, multi-agent loop |

Параллельно к собеседованиям (1 раз/нед., 30–45 мин): STAR по issues + слои, миграции, Testcontainers, границы автономии агента.

---

## Критерий перехода Copilot → полуавтономия

Переходи, когда **3 раза подряд** без сюрпризов:

- Explorer верно указал точки расширения;
- TDD-цикл не уходил в лишний scope;
- PR проходил review с ≤ 2 раундами правок;
- daily loop сам приносил полезный backlog.

---

## Как обновлять этот файл

После каждой завершённой фичи или сломанного процесса — поправь 1–3 пункта (DoD, guardrails, порядок).  
Не превращай playbook в полный дамп промптов: длинные промпты держи в `.cursor/rules` или `prompts/`.
