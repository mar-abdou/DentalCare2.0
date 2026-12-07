
package ma.dentalPro.dto.agenda.request;

import java.time.LocalDateTime;

/** Données nécessaires à la planification d'un rendez-vous. */
public record RendezVousCreateRequest(
        Long idPatient,
        Long idMedecin,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif
) { }

