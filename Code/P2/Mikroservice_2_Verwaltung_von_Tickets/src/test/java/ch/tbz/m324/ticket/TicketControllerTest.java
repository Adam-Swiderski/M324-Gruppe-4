package ch.tbz.m324.ticket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit Tests für den Endpoint {@code POST /api/tickets} (US3).
 * <p>
 * Isolation: {@code @WebMvcTest} lädt nur die Web-Schicht, dazu den echten {@link TicketService}
 * (Validierungslogik). {@link TicketRepository} und {@link EmployeeClient} (Aufruf von Mikroservice 1)
 * sind Mockito-Mocks, daher braucht es weder Datenbank noch laufenden Mitarbeiter-Service.
 */
@WebMvcTest(TicketController.class)
@Import(TicketService.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketRepository repository;

    @MockitoBean
    private EmployeeClient employeeClient;

    /**
     * Happy Path: Ein Ticket im Status DONE mit Review- und Done-Datum wird erfasst.
     * <p>
     * Given: Mitarbeiter 1 existiert laut Mikroservice 1; das Repository vergibt ID 10.<br>
     * Then: 201 Created mit allen Details inkl. UTC-Datumswerten.
     */
    @Test
    void createTicket_validInput_returns201WithAllDetails() throws Exception {
        when(employeeClient.exists(1L)).thenReturn(true);
        when(repository.save(any(Ticket.class))).thenAnswer(invocation -> {
            Ticket saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE", "title": "Login defekt", "description": "Passwort-Reset schlägt fehl",
                                 "reviewDate": "2026-11-20T08:00:00Z", "doneDate": "2026-11-21T09:30:00Z", "employeeId": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.title").value("Login defekt"))
                .andExpect(jsonPath("$.description").value("Passwort-Reset schlägt fehl"))
                .andExpect(jsonPath("$.reviewDate").value("2026-11-20T08:00:00Z"))
                .andExpect(jsonPath("$.doneDate").value("2026-11-21T09:30:00Z"))
                .andExpect(jsonPath("$.employeeId").value(1));
    }

    /**
     * Sad Path: Kein Mitarbeiter zugewiesen.
     * <p>
     * Then: 400 Bad Request mit klarer Meldung; Mikroservice 1 wird nicht aufgerufen, nichts gespeichert.
     */
    @Test
    void createTicket_withoutEmployee_returns400() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "OPEN", "title": "Login defekt"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Ein Mitarbeiter muss dem Ticket zugewiesen werden."));

        verifyNoInteractions(employeeClient);
        verify(repository, never()).save(any());
    }

    /**
     * Sad Path: Der zugewiesene Mitarbeiter existiert in Mikroservice 1 nicht.
     * <p>
     * Given: {@link EmployeeClient} meldet, dass ID 99 nicht existiert.<br>
     * Then: 400 Bad Request mit klarer Meldung; nichts gespeichert.
     */
    @Test
    void createTicket_unknownEmployee_returns400() throws Exception {
        when(employeeClient.exists(99L)).thenReturn(false);

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "OPEN", "title": "Login defekt", "employeeId": 99}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Mitarbeiter mit ID 99 existiert nicht."));

        verify(repository, never()).save(any());
    }

    /**
     * Sad Path: Ein Datum ist gesetzt, obwohl der passende Statuswechsel noch nicht erfolgt ist.
     * <p>
     * Fall 1: Review-Datum bei Status OPEN. Fall 2: Done-Datum bei Status REVIEW.<br>
     * Then: 400 Bad Request mit klarer Meldung; nichts gespeichert.
     *
     * @param status        Status des Tickets
     * @param dateField     gesetztes Datumsfeld
     * @param expectedError erwartete Fehlermeldung
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            OPEN   | reviewDate | Review-Datum darf nur bei Status REVIEW oder DONE gesetzt werden.
            REVIEW | doneDate   | Done-Datum darf nur bei Status DONE gesetzt werden.
            """)
    void createTicket_dateWithoutMatchingStatus_returns400(String status, String dateField, String expectedError)
            throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "%s", "title": "Login defekt", "employeeId": 1, "%s": "2026-11-20T08:00:00Z"}
                                """.formatted(status, dateField)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(expectedError));

        verify(repository, never()).save(any());
    }
}
