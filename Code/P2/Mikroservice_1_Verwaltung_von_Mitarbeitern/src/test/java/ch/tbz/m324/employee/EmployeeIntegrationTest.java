package ch.tbz.m324.employee;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integrationstest: Controller, Validierung, Repository und echte H2-Datenbank zusammen (keine Mocks).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EmployeeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createdEmployee_isReturnedByGet() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Keine Mitarbeiter vorhanden."));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Anna", "lastName": "Muster", "joinDate": "01.03.2024", "skillLevel": 3}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("1 Mitarbeiter gefunden."))
                .andExpect(jsonPath("$.employees[0].firstName").value("Anna"))
                .andExpect(jsonPath("$.employees[0].joinDate").value("01.03.2024"));
    }

    @Test
    void invalidEmployee_isNotStored() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "", "lastName": "Muster", "joinDate": "01.03.2024", "skillLevel": 9}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/employees"))
                .andExpect(jsonPath("$.employees").isEmpty());
    }
}
