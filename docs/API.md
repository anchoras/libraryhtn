# Эндпоинты API

Базовый URL: `localhost:1444`

## Список эндпоинтов

| Что делает | Метод | Путь | Тело / параметры | Пример |
|---|---|---|---|---|
| Получение всех книг | GET | `/api/v1/book/all` | — | `GET /api/v1/book/all` |
| Получение книги по id | GET | `/api/v1/book/{id}` | `id` в пути | `GET /api/v1/book/550e8400-e29b-41d4-a716-446655440000` |
| Добавление книги | POST | `/api/v1/book` | JSON `BookDto` | См. раздел «Примеры JSON-запросов» |
| Частичное редактирование книги (обновляются только переданные не-null поля) | PATCH | `/api/v1/book` | JSON `BookDto` с обязательным `id` | См. раздел «Примеры JSON-запросов» |
| Удаление книги по id | DELETE | `/api/v1/book/{id}` | `id` в пути | `DELETE /api/v1/book/550e8400-e29b-41d4-a716-446655440000` |
| Получение книг по жёсткому фильтру (не-null поля объединяются через **И**; строки — `ILIKE`, `isRead` и `format` — точное совпадение) | POST | `/api/v1/book/filter` | JSON `BookRequest` | См. раздел «Примеры JSON-запросов» |
| Получение книг по мягкому фильтру (подстрока в `title`, `creator`, `tags`, `impressions`, `format`; до 3 на поле, всего до 10) | GET | `/api/v1/book/filter` | query-параметр `request` | `GET /api/v1/book/filter?request=булгаков` |

## Примеры JSON-запросов

### POST `/api/v1/book` — добавление

Обязательные поля: `title`, `creator`, `isRead`, `format`.  
`id` генерируется автоматически.

```json
{
    "id": null,
    "title": "Мастер и Маргарита",
    "creator": "Булгаков",
    "tags": "классика, роман",
    "isRead": false,
    "format": "physical",
    "impressions": null
}
```

### PATCH `/api/v1/book` — редактирование

Обязательно: `id`. Хотя бы одно остальное поле — не-null.

```json
{
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": null,
    "creator": null,
    "tags": "прочитано",
    "isRead": true,
    "format": null,
    "impressions": "Отличная книга"
}
```

### POST `/api/v1/book/filter` — жёсткий фильтр

Хотя бы одно поле в `bookFilter` должно быть заполнено.

```json
{
    "bookFilter": {
        "title": null,
        "creator": null,
        "tags": null,
        "isRead": false,
        "format": "borrowed",
        "impressions": null
    }
}
```

## Справочно

| Поле | Тип | Значения / примечания |
|---|---|---|
| `id` | UUID | Генерируется при создании; обязателен при PATCH |
| `title` | string | Обязателен при POST |
| `creator` | string | Обязателен при POST |
| `tags` | string | Необязателен |
| `isRead` | boolean | Обязателен при POST |
| `format` | enum | `"physical"`, `"audio"`, `"ebook"`, `"borrowed"` — обязателен при POST |
| `impressions` | string | Необязателен |

### Формат ответа (`BookDto`)

```json
{
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Мастер и Маргарита",
    "creator": "Булгаков",
    "tags": "классика, роман",
    "isRead": false,
    "format": "physical",
    "impressions": null
}
```

DELETE возвращает пустое тело. Остальные эндпоинты — один `BookDto` или массив `BookDto[]`.
