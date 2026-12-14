package ch.tbz.m324.employee;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit Tests für die Endpoints von {@link EmployeeController}:
 * {@code POST /api/employees} (US1) und {@code GET /api/employees} (US2).
 * <p>
 * Isolation: {@code @WebMvcTest} lädt nur die Web-Schicht (Controller, Validierung,
 * {@link GlobalExceptionHandler}). Das {@link EmployeeRepository} ist ein Mockito-Mock,
 * daher braucht es weder Datenbank noch laufenden Server.
 */
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeRepository repository;

    /**
     * US1 Happy Path: Ein gültiger Mitarbeiter wird erfasst.
     * <p>
     * Given: gültige Eingabe (Max Muster, 15.05.2021, Skilllevel 4); das Repository vergibt ID 1.<br>
     * Then: 201 Created mit generierter ID und allen Feldern.
     */
    @Test
    void createEmployee_validInput_returns201WithGeneratedId() throws Exception {
        when(repository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Max", "lastName": "Muster", "joinDate": "15.05.2021", "skillLevel": 4}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("Max"))
                .andExpect(jsonPath("$.lastName").value("Muster"))
                .andExpect(jsonPath("$.joinDate").value("15.05.2021"))
                .andExpect(jsonPath("$.skillLevel").value(4));
    }

    /**
     * US1 Sad Path: Skilllevel ausserhalb von 1-5 (Grenzwerte 0 und 6).
     * <p>
     * Then: 400 Bad Request mit klarer Meldung; es wird nichts gespeichert.
     *
     * @param skillLevel ungültiger Skilllevel
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void createEmployee_skillLevelOutOfRange_returns400(int skillLevel) throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Max", "lastName": "Muster", "joinDate": "15.05.2021", "skillLevel": %d}
                                """.formatted(skillLevel)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Skilllevel muss zwischen 1 und 5 liegen."));

        verify(repository, never()).save(any());
    }

    /**
     * US1 Sad Path: Der Vorname fehlt.
     * <p>
     * Then: 400 Bad Request mit Meldung zum Vornamen; es wird nichts gespeichert.
     */
    @Test
    void createEmployee_missingFirstName_returns400() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lastName": "Muster", "joinDate": "15.05.2021", "skillLevel": 4}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Vorname darf nicht leer sein."));

        verify(repository, never()).save(any());
    }

    /**
     * US2 Happy Path: Alle Mitarbeiter werden mit allen Feldern zurückgegeben.
     * <p>
     * Given: Das Repository liefert zwei Mitarbeiter.<br>
     * Then: 200 OK, Meldung "2 Mitarbeiter gefunden." und alle Felder (ID, Vorname, Nachname,
     * Beitrittsdatum, Skilllevel).
     */
    @Test
    void getAllEmployees_employeesExist_returnsAllFields() throws Exception {
        when(repository.findAll()).thenReturn(List.of(
                employee(1L, "Max", "Muster", LocalDate.of(2021, 5, 15), 4),
                employee(2L, "Anna", "Beispiel", LocalDate.of(2023, 1, 2), 2)));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("2 Mitarbeiter gefunden."))
                .andExpect(jsonPath("$.employees.length()").value(2))
                .andExpect(jsonPath("$.employees[0].id").value(1))
                .andExpect(jsonPath("$.employees[0].firstName").value("Max"))
                .andExpect(jsonPath("$.employees[0].lastName").value("Muster"))
                .andExpect(jsonPath("$.employees[0].joinDate").value("15.05.2021"))
                .andExpect(jsonPath("$.employees[0].skillLevel").value(4))
                .andExpect(jsonPath("$.employees[1].id").value(2));
    }

    /**
     * US2 Sad Path: Es sind keine Mitarbeiter erfasst.
     * <p>
     * Then: 200 OK mit leerer Liste und der Meldung "Keine Mitarbeiter vorhanden.".
     */
    @Test
    void getAllEmployees_noEmployees_returnsMessage() throws Exception {
        when(repository.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Keine Mitarbeiter vorhanden."))
                .andExpect(jsonPath("$.employees").isEmpty());
    }

    /**
     * US2 Sad Path: Die Abfrage schlägt in der Datenbank fehl.
     * <p>
     * Given: Das Repository wirft eine {@link DataAccessResourceFailureException}.<br>
     * Then: 500 mit klarer Fehlermeldung statt Stacktrace.
     */
    @Test
    void getAllEmployees_databaseError_returns500WithMessage() throws Exception {
        when(repository.findAll()).thenThrow(new DataAccessResourceFailureException("DB nicht erreichbar"));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Datenbankfehler: Bitte später erneut versuchen."));
    }

    private static Employee employee(Long id, String firstName, String lastName, LocalDate joinDate, int skillLevel) {
        Employee employee = new Employee();
        employee.setId(id);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employee.setJoinDate(joinDate);
        employee.setSkillLevel(skillLevel);
        return employee;
    }
}
