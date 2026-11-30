package ch.tbz.m324.employee;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke Test: Der komplette Spring-Kontext inkl. H2-Datenbank und JPA-Mapping startet.
 */
@SpringBootTest
class EmployeeApplicationTests {

    /** Schlägt fehl, wenn die Applikation nicht starten kann (z. B. fehlerhaftes Mapping). */
    @Test
    void contextLoads() {
    }
}
