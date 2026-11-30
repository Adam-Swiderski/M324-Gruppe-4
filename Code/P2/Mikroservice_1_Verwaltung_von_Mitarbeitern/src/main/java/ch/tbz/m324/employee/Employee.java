package ch.tbz.m324.employee;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Mitarbeiter (JPA-Entity und JSON-Modell der API). */
@Entity
@JsonPropertyOrder({"id", "firstName", "lastName", "joinDate", "skillLevel"})
public class Employee {

    /** Wird von der Datenbank generiert; Werte aus dem Request werden ignoriert. */
    @Id
    @GeneratedValue
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "Vorname darf nicht leer sein.")
    private String firstName;

    @NotBlank(message = "Nachname darf nicht leer sein.")
    private String lastName;

    @NotNull(message = "Beitrittsdatum ist erforderlich (Format dd.MM.yyyy).")
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate joinDate;

    @NotNull(message = "Skilllevel ist erforderlich (1-5).")
    @Min(value = 1, message = "Skilllevel muss zwischen 1 und 5 liegen.")
    @Max(value = 5, message = "Skilllevel muss zwischen 1 und 5 liegen.")
    private Integer skillLevel;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate joinDate) { this.joinDate = joinDate; }

    public Integer getSkillLevel() { return skillLevel; }
    public void setSkillLevel(Integer skillLevel) { this.skillLevel = skillLevel; }
}
