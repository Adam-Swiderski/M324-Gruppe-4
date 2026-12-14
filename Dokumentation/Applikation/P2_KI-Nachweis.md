# P2 – KI-Nachweis

- **Tool:** Claude Code (Claude Opus 5.5) als Co-Pilot.
- **Basis-Prompt (Kurzfassung):** Auftrag P2 mit den User Stories 1–3 eingefügt, mit der Vorgabe: «Halte alles sehr kurz und implementiere es minimalistisch und nur das, was wirklich erfordert ist.»
- **Übernommene Vorschläge:** zwei getrennte Spring-Boot-Projekte mit je eigener H2-DB, Endpoints für US1–US3, Validierung mit klaren Fehlermeldungen, Unit Tests (`@WebMvcTest`, Mockito) mit JavaDoc.
- **Notwendige Verbesserungen:**
  - JSON-Felder wurden alphabetisch ausgegeben (`id` mitten im Objekt). Mit `@JsonPropertyOrder` wurde das angepasst, damit die Liste übersichtlich ist (US2).
  - IntelliJ 2026.1 konnte mit dem generierten Maven-Wrapper (Maven 3.10.1) keine Abhängigkeiten laden («Cannot resolve symbol»). Deshalb wurde der Wrapper auf Maven 3.9.11 festgelegt.
- **Testresultate (`./mvnw test`):** Mikroservice 1: 8 Tests, 0 Fehler · Mikroservice 2: 6 Tests, 0 Fehler.
- **Eigene Entscheidungen:** _vom Team zu ergänzen_

## Ausgewählter Einsatz mit Prüfbeleg

**Geprüfte KI-Aussage:** Der Ticket-Service prüft den Mitarbeiter über `GET /api/employees` von Mikroservice 1 (nicht über dessen DB) und meldet Fehler klar.

**Validierung:** In den Unit Tests ist dieser Aufruf gemockt. Deshalb wurden beide Services lokal gestartet und mit `curl` geprüft. Ergebnis: Aussage bestätigt. Dabei fiel die oben genannte Feldreihenfolge auf.

```text
POST :8081/api/tickets   (Mitarbeiter 1 existiert noch nicht) -> 400 {"error":"Mitarbeiter mit ID 1 existiert nicht."}
POST :8080/api/employees (Max Muster)                          -> 201 {"firstName":"Max","id":1,...}
POST :8081/api/tickets   (REVIEW, employeeId 1)                -> 201 {...,"id":1,"reviewDate":"2026-11-20T08:00:00Z","status":"REVIEW",...}
POST :8081/api/tickets   (Mikroservice 1 gestoppt)             -> 503 {"error":"Mitarbeiter-Service ist nicht erreichbar. Bitte später erneut versuchen."}
```
