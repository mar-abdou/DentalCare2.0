
package ma.dentalPro.dto.agenda.response;

import java.time.LocalDateTime;

/** Indisponibilité destinée à l'affichage. */
public record IndisponibiliteDto(
        Long id,
        Long idMedecin,
        String medecinNomComplet,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif
) { }
