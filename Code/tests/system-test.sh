#!/usr/bin/env bash
# Systemtest: startet beide Mikroservices als JAR und prüft die echte Kommunikation über HTTP.
# Aufruf: Code/tests/system-test.sh <employee-service.jar> <ticket-service.jar>
set -u

EMPLOYEE_JAR="$1"
TICKET_JAR="$2"
EMP_URL="http://localhost:8080/api/employees"
TICKET_URL="http://localhost:8081/api/tickets"
FAILED=0

wait_for() { # wartet bis zu 60 s, bis die URL antwortet
  for _ in $(seq 1 60); do
    curl -s -o /dev/null "$1" && return 0
    sleep 1
  done
  echo "FEHLER: $1 ist nicht gestartet"; exit 1
}

check() { # check <Beschreibung> <erwarteter Status> <tatsächlicher Status>
  if [ "$2" = "$3" ]; then
    echo "OK    $1 (HTTP $3)"
  else
    echo "FEHLER $1: erwartet HTTP $2, erhalten HTTP $3"; FAILED=1
  fi
}

post() { # post <URL> <JSON> -> gibt HTTP-Status aus, Body in /tmp/body.json
  curl -s -o /tmp/body.json -w "%{http_code}" -X POST -H "Content-Type: application/json" -d "$2" "$1"
}

java -jar "$EMPLOYEE_JAR" > employee-service.log 2>&1 &
EMP_PID=$!
java -jar "$TICKET_JAR" > ticket-service.log 2>&1 &
TICKET_PID=$!
trap 'kill $EMP_PID $TICKET_PID 2>/dev/null' EXIT

wait_for "$EMP_URL"
wait_for "http://localhost:8081/"

STATUS=$(post "$EMP_URL" '{"firstName":"Anna","lastName":"Muster","joinDate":"01.03.2024","skillLevel":3}')
check "Mitarbeiter anlegen" 201 "$STATUS"
EMP_ID=$(grep -o '"id":[0-9]*' /tmp/body.json | head -1 | cut -d: -f2)

STATUS=$(post "$TICKET_URL" "{\"status\":\"OPEN\",\"title\":\"Drucker defekt\",\"employeeId\":$EMP_ID}")
check "Ticket für existierenden Mitarbeiter" 201 "$STATUS"

STATUS=$(post "$TICKET_URL" '{"status":"OPEN","title":"Drucker defekt","employeeId":9999}')
check "Ticket für unbekannten Mitarbeiter" 400 "$STATUS"

kill $EMP_PID; wait $EMP_PID 2>/dev/null
STATUS=$(post "$TICKET_URL" "{\"status\":\"OPEN\",\"title\":\"Drucker defekt\",\"employeeId\":$EMP_ID}")
check "Ticket bei ausgefallenem Mitarbeiter-Service" 503 "$STATUS"

if [ "$FAILED" -ne 0 ]; then
  echo "Systemtest fehlgeschlagen. Logs:"; tail -n 30 employee-service.log ticket-service.log
  exit 1
fi
echo "Systemtest erfolgreich."
