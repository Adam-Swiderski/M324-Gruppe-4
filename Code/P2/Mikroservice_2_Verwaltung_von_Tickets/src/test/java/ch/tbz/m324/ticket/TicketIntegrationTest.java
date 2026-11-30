package ch.tbz.m324.ticket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integrationstest: Controller, Service, Repository und echte H2-Datenbank zusammen.
 * Nur der Aufruf von Mikroservice 1 ({@link EmployeeClient}) ist gemockt; die echte
 * Kommunikation prüft der Systemtest in der Pipeline.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TicketIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository repository;

    @MockitoBean
    private EmployeeClient employeeClient;

    @Test
    void validTicket_isStoredInDatabase() throws Exception {
        when(employeeClient.exists(1L)).thenReturn(true);

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "OPEN", "title": "Drucker defekt", "employeeId": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        assertThat(repository.findAll())
                .singleElement()
                .satisfies(t -> assertThat(t.getTitle()).isEqualTo("Drucker defekt"));
    }

    @Test
    void ticketForUnknownEmployee_isNotStored() throws Exception {
        when(employeeClient.exists(99L)).thenReturn(false);

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "OPEN", "title": "Drucker defekt", "employeeId": 99}
                                """))
                .andExpect(status().isBadRequest());

        assertThat(repository.findAll()).isEmpty();
    }
}
