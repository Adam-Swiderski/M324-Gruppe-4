package ch.tbz.m324.ticket;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke Test: Der komplette Spring-Kontext inkl. H2-Datenbank und JPA-Mapping startet.
 * Mikroservice 1 muss dafür nicht laufen (er wird erst beim Erfassen eines Tickets aufgerufen).
 */
@SpringBootTest
class TicketApplicationTests {

    /** Schlägt fehl, wenn die Applikation nicht starten kann (z. B. fehlerhaftes Mapping). */
    @Test
    void contextLoads() {
    }
}
