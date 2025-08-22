
# Employee Vacation Service

## Build & Run

```bash
./gradlew test
./gradlew bootRun
```

## API

- `GET /api/employees` — list all employees  
  - Query params:  
    - `limit` (int, default=50, max=200) — max items per page  
    - `after` (UUID) — return employees strictly after this ID (cursor-style pagination)  
    - `type` (enum: HOURLY, SALARIED) — filter employees by type
- `GET /api/employees/{id}` — fetch one
- `POST /api/employees/{id}/work` — body `{ "days": 5 }`
- `POST /api/employees/{id}/vacation` — body `{ "days": 1.5 }`


- Swagger UI: `/swagger-ui/index.html`
- API docs (group `v1`): `/v3/api-docs/v1`