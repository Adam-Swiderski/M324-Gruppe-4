# P3 – Continuous Integration

## Überblick

Die CI läuft mit **GitHub Actions** und baut und testet beide Mikroservices aus P2
(`employee-service`, `ticket-service`; Java 21, Spring Boot, Maven Wrapper). CD gehört nicht zu P3.

| Datei | Zweck |
|---|---|
| `.github/workflows/ci-aufgeteilt.yml` | **Variante B, finale CI** |
| `.github/workflows/ci-kombiniert.yml` | Variante A, nur noch für den Vergleich (manuell startbar) |
| `Code/tests/system-test.sh` | Systemtest mit beiden laufenden Services |

## GitHub Actions: Grundlagen

| Begriff | Bedeutung | Bei uns |
|---|---|---|
| Workflow | YAML-Datei unter `.github/workflows/`, beschreibt eine Pipeline | `ci-aufgeteilt.yml`, `ci-kombiniert.yml` |
| Event / Trigger | Ereignis, das einen Workflow startet (`on:`) | `push`, `pull_request`, `workflow_dispatch` |
| Job | Gruppe von Schritten auf einer eigenen, frischen VM. Jobs laufen ohne Abhängigkeit parallel | `build-test`, `system-test` |
| Step | Einzelner Befehl (`run:`) oder fertige Action (`uses:`) innerhalb eines Jobs, läuft nacheinander | `./mvnw -B verify`, `actions/checkout@v4` |
| Runner | Maschine, die einen Job ausführt | `ubuntu-latest` (von GitHub gehostet) |
| Matrix | Derselbe Job wird mit verschiedenen Werten mehrfach gestartet | ein Job pro Service |
| `needs` | Job startet erst, wenn die genannten Jobs erfolgreich sind | `system-test` braucht `build-test` |
| Artefakt | Datei, die ein Job hochlädt, um sie später herunterzuladen oder an andere Jobs weiterzugeben | JARs und Testreports |
| Cache | Wiederverwendung von Dateien zwischen Läufen | Maven-Repository über `setup-java` |
| `concurrency` | Verhindert parallele Läufe derselben Gruppe | alter Lauf wird abgebrochen |

Jeder Job startet auf einer leeren VM. Darum muss jeder Job selbst auschecken und Java einrichten, und
Ergebnisse gelangen nur über Artefakte von einem Job zum nächsten.

## Trigger und Branching-Strategie

| Ereignis | Wirkung |
|---|---|
| Push auf `feat/**` oder `bugfix/**` | CI läuft auf dem Arbeitsbranch, damit Fehler vor dem PR sichtbar werden |
| Pull Request auf `main` | CI läuft und muss grün sein, bevor gemergt wird (Regel aus dem README) |
| Push auf `main` (nach dem Merge) | CI prüft den gemergten Stand. Daraus entsteht das Build-Ergebnis für P3b |
| `workflow_dispatch` | Manuell startbar, z. B. durch die Lehrperson |

Mit `concurrency` wird ein laufender Lauf auf demselben Branch abgebrochen, sobald ein neuer Push kommt.

## Teststufen

| Stufe | Tests | Wo |
|---|---|---|
| Unit | `EmployeeControllerTest`, `TicketControllerTest` (aus P2, mit Mocks) | `mvnw verify` |
| Integration | `EmployeeIntegrationTest`, `TicketIntegrationTest`: Controller, Service, Repository und echte H2-DB zusammen | `mvnw verify` |
| System | `system-test.sh` startet beide JARs und prüft über HTTP: Mitarbeiter anlegen (201), Ticket für existierenden Mitarbeiter (201), unbekannter Mitarbeiter (400), Mitarbeiter-Service gestoppt (503) | eigener Job bzw. Schritt |

## Variantenvergleich

**Variante A (kombiniert):** Ein Job baut und testet beide Services nacheinander, danach laufen der Systemtest
und der Upload.
**Variante B (aufgeteilt):** Ein Matrix-Job pro Service läuft parallel. Danach lädt ein Job `system-test`
(`needs`) die JARs herunter und testet sie.

Gemessen auf `feat/P3`, Lauf 1 mit leerem Maven-Cache (Commit `ebc3bac`,
[Lauf A](https://github.com/Adam-Swiderski/M324-Gruppe-4/actions/runs/46394175341),
[Lauf B](https://github.com/Adam-Swiderski/M324-Gruppe-4/actions/runs/46394175000)):

| Kriterium | Variante A | Variante B |
|---|---|---|
| Fachliche Korrektheit | alle Tests grün, Systemtest grün | alle Tests grün, Systemtest grün |
| Laufzeit (Wanduhr) | 60 s | 59 s |
| Verbrauchte Runner-Zeit | 56 s (1 Job) | 86 s (36 s + 32 s + 18 s) |
| Stabilität | Fehler im 1. Service stoppt den Job, der 2. Service wird nicht getestet | `fail-fast: false`: Beide Services werden immer getestet, der Systemtest läuft nur, wenn beide grün sind |
| Nachvollziehbarkeit | ein Log für alles, Fehler muss man im Log suchen | eigener Job pro Service, roter Job zeigt sofort den betroffenen Service. Testreports pro Service als Artefakt |
| Build-Ergebnis | ein ZIP mit beiden JARs | ein Artefakt pro Service mit Version und Commit, z. B. `employee-service-1.0-ebc3bac` |

Lauf 2 mit gefülltem Maven-Cache (Commit `2b070b0`,
[Lauf A](https://github.com/Adam-Swiderski/M324-Gruppe-4/actions/runs/46394473749),
[Lauf B](https://github.com/Adam-Swiderski/M324-Gruppe-4/actions/runs/46394473744)), beide Varianten grün:

| | Variante A | Variante B |
|---|---|---|
| Laufzeit (Wanduhr) | 49 s | 47 s |
| Verbrauchte Runner-Zeit | 46 s | 65 s (23 s + 25 s + 17 s) |

**Entscheid: Variante B.** Die Laufzeit ist praktisch gleich, weil die Parallelität den Overhead der
zusätzlichen Jobs (Checkout, Java-Setup, Artefakt-Download) ausgleicht. B braucht mehr Runner-Minuten. Das
spielt bei einem öffentlichen Repo keine Rolle. Entscheidend sind die bessere Fehlerlokalisierung, die
Testreports pro Service und die getrennten, eindeutig benannten Build-Ergebnisse. Damit kann P3b jeden Service
einzeln versionieren und publizieren. Mit weiteren Services skaliert B ausserdem ohne längere Laufzeit.

## Effizienz und Fehlerbehandlung

- Maven-Cache über `actions/setup-java` (`cache: maven`).
- `timeout-minutes` pro Job gegen hängende Läufe.
- Testreports werden mit `if: always()` auch bei Fehlern hochgeladen.
- Der Systemtest gibt bei einem Fehler die letzten Log-Zeilen beider Services aus und endet mit Exit-Code 1.

## Verhalten bei einem fehlgeschlagenen Test (Variante B)

1. Der Matrix-Job des betroffenen Services wird rot, der andere Service läuft trotzdem fertig.
2. Es wird kein JAR für den betroffenen Service hochgeladen. Der Testreport ist aber vorhanden.
3. `system-test` wird übersprungen, der ganze Lauf ist rot. Ein PR auf `main` darf nicht gemergt werden.
4. Ursache eingrenzen: roten Job öffnen, im Schritt «Build, Unit- und Integrationstests» die Surefire-Ausgabe
   lesen, bei Bedarf `testreports-<service>` herunterladen.

### Beleg: absichtlich roter Lauf

Auf dem Wegwerf-Branch `feat/p3-fail-demo` (Commit `3a08212`, nicht gemergt) wurde im `TicketIntegrationTest`
die Erwartung von `isCreated()` (201) auf `isOk()` (200) geändert.
[Lauf](https://github.com/Adam-Swiderski/M324-Gruppe-4/actions/runs/49236307115), Dauer 32 s:

| Job | Ergebnis |
|---|---|
| Build & Test ticket-service | ❌ failure. Schritt «Build, Unit- und Integrationstests» rot, JAR-Upload übersprungen, Testreport hochgeladen |
| Build & Test employee-service | ✅ success, läuft trotz Fehler im anderen Job fertig (`fail-fast: false`) |
| Systemtest (beide Services) | ⏭️ skipped (wegen `needs`) |

Artefakte: `employee-service-1.0-3a08212`, `testreports-employee-service`, `testreports-ticket-service`.
Es gibt kein JAR für den ticket-service. Damit ist die Vorhersage oben bestätigt.

Eingrenzung der Ursache anhand des Logs:

1. In der Übersicht ist nur der Job `ticket-service` rot. Der Fehler liegt also in diesem Service.
2. Der rote Schritt ist «Build, Unit- und Integrationstests». Es ist also kein Infrastrukturproblem (Checkout und Java-Setup sind grün).
3. In der Surefire-Ausgabe steht die betroffene Testklasse mit Methode und Zeile:
   ```
   [ERROR] TicketIntegrationTest.validTicket_isStoredInDatabase:46 Status expected:<200> but was:<201>
   [ERROR] Tests run: 8, Failures: 1, Errors: 0, Skipped: 0
   ```
4. `Failures` bedeutet, dass eine Assertion fehlgeschlagen ist (bei `Errors` wäre es eine Exception). Die
   Applikation liefert korrekt 201, also ist der Test falsch und nicht der Code.

## Build-Ergebnis für P3b

Jeder erfolgreiche Lauf erzeugt pro Service ein ausführbares Spring-Boot-JAR als Artefakt
`<service>-<pom-version>-<commit>` (14 Tage aufbewahrt). Version und Commit machen das Ergebnis eindeutig
nachvollziehbar. P3b kann hier ansetzen und es versioniert (SemVer-Tag auf `main`) in eine Registry publizieren.

## Zugriff und Regeln für `main`

- Das Repo ist öffentlich. Die Lehrperson sieht alle Workflows, Läufe, Logs und Artefakte unter «Actions».
- Damit sie einen Lauf selbst starten kann («Run workflow», `workflow_dispatch`), braucht sie Schreibrechte im
  Repo. Der Repo-Owner lädt sie dazu als Collaborator ein.
- Branch Protection auf `main` (Stand 2026-12-14: **noch offen**, nur der Repo-Owner kann sie einrichten): PR
  verlangen, kein direkter Push, Pflicht-Checks `Build & Test employee-service`, `Build & Test ticket-service`
  und `Systemtest (beide Services)`. So wird die Regel «nur mit grüner Pipeline mergen» technisch erzwungen und
  nicht nur abgemacht.

## KI-Nutzung und Validierung

Wir haben Claude Code (Anthropic) als Assistenz eingesetzt. Jeder übernommene Vorschlag wurde mit einem
Pipeline-Lauf, einem Log oder einem Test geprüft:

| Von der KI erstellt oder vorgeschlagen | Validierung |
|---|---|
| Entwurf der beiden Workflows (Variante A und B) | Beide Varianten grün in Lauf 1 und Lauf 2 (Links oben) |
| `fail-fast: false` in der Matrix | Roter Lauf: employee-service läuft trotz Fehler im ticket-service fertig |
| `if: always()` beim Upload der Testreports | Roter Lauf: `testreports-ticket-service` ist vorhanden |
| Systemtest über `needs` vom Build abhängig | Roter Lauf: Systemtest übersprungen |
| Artefaktname `<service>-<version>-<sha>` | Artefakt `employee-service-1.0-3a08212` im Lauf |
| Entwurf der Integrationstests und von `system-test.sh` | Lokal mit `mvnw verify` und in jedem CI-Lauf grün. Der absichtlich falsche Test wird korrekt rot |
| Entwurf dieser Dokumentation | Zahlen und Ergebnisse mit den verlinkten Läufen abgeglichen |

Die Messwerte stammen aus den echten Läufen, nicht von der KI. Den Entscheid für Variante B können wir mit den
Kriterien und Läufen oben selbst begründen.
