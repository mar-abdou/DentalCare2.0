
package ma.dentalPro.dto.agenda.request;

import java.time.LocalDateTime;

/** Données nécessaires à la modification ou au déplacement d'un rendez-vous. */
public record RendezVousUpdateRequest(
        Long idRdv,
        Long idMedecin,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif
) { }
