package ch.tbz.m324.ticket;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Ticket (JPA-Entity und JSON-Modell der API). Datumswerte sind UTC ({@link Instant}). */
@Entity
@JsonPropertyOrder({"id", "status", "title", "description", "reviewDate", "doneDate", "employeeId"})
public class Ticket {

    /** Wird von der Datenbank generiert; Werte aus dem Request werden ignoriert. */
    @Id
    @GeneratedValue
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "Status ist erforderlich (OPEN, IN_PROGRESS, REVIEW, DONE).")
    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @NotBlank(message = "Titel darf nicht leer sein.")
    private String title;

    @Column(length = 2000)
    private String description;

    private Instant reviewDate;

    private Instant doneDate;

    /** ID des zugewiesenen Mitarbeiters aus Mikroservice 1. */
    @NotNull(message = "Ein Mitarbeiter muss dem Ticket zugewiesen werden.")
    private Long employeeId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public TicketStatus getStatus() { return status; }
    public void setStatus(TicketStatus status) { this.status = status; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Instant getReviewDate() { return reviewDate; }
    public void setReviewDate(Instant reviewDate) { this.reviewDate = reviewDate; }

    public Instant getDoneDate() { return doneDate; }
    public void setDoneDate(Instant doneDate) { this.doneDate = doneDate; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
}
