
package ma.dentalPro.dto.agenda.response;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.StatutRdv;

/** Rendez-vous destiné à l'affichage : aucune donnée clinique. */
public record RendezVousDto(
        Long id,
        Long idPatient,
        String patientNomComplet,
        String patientTelephone,
        String numeroDossier,
        Long idMedecin,
        String medecinNomComplet,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif,
        StatutRdv statut,
        LocalDateTime heureArrivee
) { }

