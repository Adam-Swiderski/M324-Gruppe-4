package ch.tbz.m324.employee;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeRepository repository;

    public EmployeeController(EmployeeRepository repository) {
        this.repository = repository;
    }

    /** US1: Mitarbeiter erfassen. Die ID wird beim Speichern generiert. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Employee create(@Valid @RequestBody Employee employee) {
        return repository.save(employee);
    }

    /** US2: Alle Mitarbeiter auslesen, mit Meldung falls keine vorhanden sind. */
    @GetMapping
    public EmployeeList findAll() {
        List<Employee> employees = repository.findAll();
        String message = employees.isEmpty()
                ? "Keine Mitarbeiter vorhanden."
                : employees.size() + " Mitarbeiter gefunden.";
        return new EmployeeList(message, employees);
    }

    /** Antwort von US2. */
    public record EmployeeList(String message, List<Employee> employees) {
    }
}
