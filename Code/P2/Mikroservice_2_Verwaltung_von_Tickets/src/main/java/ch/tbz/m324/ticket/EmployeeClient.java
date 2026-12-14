package ch.tbz.m324.ticket;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Greift über den Endpoint von US2 (GET /api/employees) auf Mikroservice 1 zu, nicht auf dessen Datenbank. */
@Component
public class EmployeeClient {

    private final RestClient restClient;

    public EmployeeClient(@Value("${employee-service.url}") String employeeServiceUrl) {
        this.restClient = RestClient.create(employeeServiceUrl);
    }

    /** Prüft, ob ein Mitarbeiter mit dieser ID in Mikroservice 1 existiert. */
    public boolean exists(Long employeeId) {
        try {
            EmployeeList response = restClient.get().uri("/api/employees").retrieve().body(EmployeeList.class);
            return response != null && response.employees() != null
                    && response.employees().stream().anyMatch(e -> employeeId.equals(e.id()));
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Mitarbeiter-Service ist nicht erreichbar. Bitte später erneut versuchen.");
        }
    }

    /** Antwort von GET /api/employees; nur die benötigten Felder. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record EmployeeList(List<Employee> employees) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Employee(Long id) {
    }
}
