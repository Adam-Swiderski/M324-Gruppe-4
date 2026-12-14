# P2 – Ticketsystem v1.0

Zwei unabhängige Spring-Boot-Projekte (Java 21, Maven), je mit eigener H2-In-Memory-Datenbank.

| Ordner | Port | Endpoint | User Story |
|---|---|---|---|
| `Mikroservice_1_Verwaltung_von_Mitarbeitern` | 8080 | `POST /api/employees` | US1 Mitarbeiter erfassen |
| | | `GET /api/employees` | US2 Alle Mitarbeiter auslesen |
| `Mikroservice_2_Verwaltung_von_Tickets` | 8081 | `POST /api/tickets` | US3 Ticket erfassen (prüft den Mitarbeiter über `GET :8080/api/employees`) |

## Tests und Start (im jeweiligen Ordner, JDK 21 oder neuer)

```bash
./mvnw test              # Unit Tests, isoliert: DB und Mikroservice 1 sind gemockt (Windows: mvnw.cmd test)
./mvnw spring-boot:run   # Start; für US3 zuerst Mikroservice 1 starten
```

## Beispiele

```json
POST /api/employees  {"firstName": "Max", "lastName": "Muster", "joinDate": "15.05.2021", "skillLevel": 4}
POST /api/tickets    {"status": "REVIEW", "title": "Login defekt", "reviewDate": "2026-11-20T08:00:00Z", "employeeId": 1}
```

- Status: `OPEN`, `IN_PROGRESS`, `REVIEW`, `DONE`; Datum in UTC (ISO-8601).
- Review-Datum nur bei `REVIEW`/`DONE`, Done-Datum nur bei `DONE`.
- Fehler: `{"error": "..."}` mit 400 (Eingabe), 500 (Datenbank), 503 (Mikroservice 1 nicht erreichbar).

## Integrationstests

- Vorhanden: `*ApplicationTests` startet pro Service den ganzen Kontext inkl. H2.
- Geplant (mit CI-Pipeline): `POST` → `GET` gegen die echte H2-DB, sowie `POST /api/tickets` gegen einen laufenden Mikroservice 1.
