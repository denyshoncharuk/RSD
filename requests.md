# requests.md — приклади запитів (книгарня)

Запуск: `docker compose up -d` → `JAVA_HOME=<jdk21> ./mvnw spring-boot:run`
(порт 8080 зайнятий — `SERVER_PORT=8082 ./mvnw spring-boot:run`; нижче `localhost:8080`).
Кирилицю в query-параметрах передаємо через `curl -G --data-urlencode`.
Відповіді нижче — реальні, зняті із запущеного застосунку на сидах Liquibase (12 книг).

## CRUD (практичне 1.3)

```bash
curl http://localhost:8080/api/books                       # перелік (картки)
curl http://localhost:8080/api/books/1                     # одна книга (деталі)
curl -i http://localhost:8080/api/books/999                # → 404
curl -i -X POST http://localhost:8080/api/books -H "Content-Type: application/json" \
  -d '{"title":"Тестова","authorId":1,"price":99.9,"year":2024,"genre":"Поезія","description":"нова книга"}'   # → 201
curl -i -X PUT http://localhost:8080/api/books/13 -H "Content-Type: application/json" \
  -d '{"title":"Тестова (2 вид.)","authorId":2,"price":120,"year":2025,"genre":"Поезія"}'                     # → 200 / 404
curl -i -X DELETE http://localhost:8080/api/books/13       # → 204, повторно → 404
```

Фільтр за жанром у переліку: `curl -G localhost:8080/api/books --data-urlencode "genre=детектив"`
→ `[{"id":10,"title":"Вбивство у Східному експресі","authorName":"Агата Крісті","price":210.0,"genre":"Детектив",...}]`

Валідація (→ 400):
```bash
curl -i -X POST http://localhost:8080/api/books -H "Content-Type: application/json" \
  -d '{"title":"","authorId":1,"price":-5,"year":2000,"genre":"G"}'
# {"status":400,"error":"Bad Request","message":"Помилка валідації вхідних даних",
#  "details":["title: must not be blank","price: must be greater than 0"]}
```

## Пагінація і сортування (`/page`)

Сторінка 0 (3 найдорожчі):
```bash
curl "http://localhost:8080/api/books/page?page=0&size=3&sort=price,desc"
```
```json
{"content":[{"id":7,"title":"Дюна","authorName":"Френк Герберт","price":410.0,...},
            {"id":3,"title":"Кобзар","authorName":"Тарас Шевченко","price":320.0,...},
            {"id":9,"title":"Фундація","authorName":"Айзек Азімов","price":285.0,...}],
 "page":0,"size":3,"totalElements":12,"totalPages":4}
```
Сторінка 1 (інший вміст — «Мойсей», «1984», «Захар Беркут»; `page=1`, `totalPages=4`):
```bash
curl "http://localhost:8080/api/books/page?page=1&size=3&sort=price,desc"
```

## Повнотекстовий пошук (`/search`)

```bash
# за словом (з опису)
curl -G localhost:8080/api/books/search --data-urlencode "q=роман"
# → [{"id":5,"title":"1984",...},{"id":9,"title":"Фундація",...}]

# кілька слів звужують результат (логічне «І»)
curl -G localhost:8080/api/books/search --data-urlencode "q=роботів три"
# → [{"id":8,"title":"Я, робот",...}]

# за словом з назви
curl -G localhost:8080/api/books/search --data-urlencode "q=Беркут"
# → [{"id":1,"title":"Захар Беркут",...}]

# підрядок слова НЕ знаходить (на відміну від LIKE)
curl -G localhost:8080/api/books/search --data-urlencode "q=Квант"   # → []
```
Після `PUT` тригер перераховує `search_vector`: пошук «тухольців навали» знаходить «Захар Беркут».

## Фільтр за полем

```bash
# жанр (+ пагінація)
curl -G localhost:8080/api/books/page --data-urlencode "genre=Наукова фантастика" --data-urlencode "size=10"
# → totalElements=3: «Дюна», «Я, робот», «Фундація»

# автор (підрядок, без урахування регістру)
curl -G localhost:8080/api/books/page --data-urlencode "author=франко"
# → totalElements=2: «Захар Беркут», «Мойсей»
```
