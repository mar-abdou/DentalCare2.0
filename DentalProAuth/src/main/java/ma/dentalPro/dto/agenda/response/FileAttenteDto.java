
package ma.dentalPro.dto.agenda.response;

import java.time.LocalDateTime;

/** Ligne de la file d'attente : position numérotée selon l'heure d'arrivée (BF-19). */
public record FileAttenteDto(
        int position,
        Long idRdv,
        String patientNomComplet,
        LocalDateTime heureArrivee,
        LocalDateTime heureRdv,
        String motif
) { }
