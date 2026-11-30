package ch.tbz.m324.ticket;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {

    private final TicketRepository repository;
    private final EmployeeClient employeeClient;

    public TicketService(TicketRepository repository, EmployeeClient employeeClient) {
        this.repository = repository;
        this.employeeClient = employeeClient;
    }

    /**
     * US3: Prüft Datumsangaben gegen den Status und den Mitarbeiter gegen Mikroservice 1,
     * danach wird das Ticket gespeichert.
     */
    public Ticket create(Ticket ticket) {
        TicketStatus status = ticket.getStatus();
        if (ticket.getReviewDate() != null && status != TicketStatus.REVIEW && status != TicketStatus.DONE) {
            throw badRequest("Review-Datum darf nur bei Status REVIEW oder DONE gesetzt werden.");
        }
        if (ticket.getDoneDate() != null && status != TicketStatus.DONE) {
            throw badRequest("Done-Datum darf nur bei Status DONE gesetzt werden.");
        }
        if (!employeeClient.exists(ticket.getEmployeeId())) {
            throw badRequest("Mitarbeiter mit ID " + ticket.getEmployeeId() + " existiert nicht.");
        }
        return repository.save(ticket);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
