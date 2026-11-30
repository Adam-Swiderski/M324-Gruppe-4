# P3 – Continuous Integration

## Überblick

Die CI läuft mit **GitHub Actions** und baut und testet beide Mikroservices aus P2
(`employee-service`, `ticket-service`; Java 21, Spring Boot, Maven Wrapper). CD gehört nicht zu P3.

| Datei | Zweck |
|---|---|
| `.github/workflows/ci-aufgeteilt.yml` | **Variante B, finale CI** |
| `.github/workflows/ci-kombiniert.yml` | Variante A, nur noch für den Vergleich (manuell startbar) |
| `Code/tests/system-test.sh` | Systemtest mit beiden laufenden Services |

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

Gemessen auf `feat/P3`, Lauf 1 mit leerem Maven-Cache (Commit `ebc3bac`):

| Kriterium | Variante A | Variante B |
|---|---|---|
| Fachliche Korrektheit | alle Tests grün, Systemtest grün | alle Tests grün, Systemtest grün |
| Laufzeit (Wanduhr) | 60 s | 59 s |
| Verbrauchte Runner-Zeit | 56 s (1 Job) | 86 s (36 s + 32 s + 18 s) |
| Stabilität | Fehler im 1. Service stoppt den Job, der 2. Service wird nicht getestet | `fail-fast: false`: Beide Services werden immer getestet, der Systemtest läuft nur, wenn beide grün sind |
| Nachvollziehbarkeit | ein Log für alles, Fehler muss man im Log suchen | eigener Job pro Service, roter Job zeigt sofort den betroffenen Service. Testreports pro Service als Artefakt |
| Build-Ergebnis | ein ZIP mit beiden JARs | ein Artefakt pro Service mit Version und Commit, z. B. `employee-service-1.0-ebc3bac` |

Lauf 2 mit gefülltem Maven-Cache (Commit `2b070b0`), beide Varianten grün:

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

## Build-Ergebnis für P3b

Jeder erfolgreiche Lauf erzeugt pro Service ein ausführbares Spring-Boot-JAR als Artefakt
`<service>-<pom-version>-<commit>` (14 Tage aufbewahrt). Version und Commit machen das Ergebnis eindeutig
nachvollziehbar. P3b kann hier ansetzen und es versioniert (SemVer-Tag auf `main`) in eine Registry publizieren.
