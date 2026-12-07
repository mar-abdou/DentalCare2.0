package ma.dentalPro.domain.agenda;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.users.Medecin;

/** Rendez-vous d'un patient (via son dossier) avec un médecin. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RendezVous {

    private Long idRdv;
    private DossierMedical dossier;
    private Medecin medecin;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String motif;
    @Builder.Default
    private StatutRdv statut = StatutRdv.PLANIFIE;
    private LocalDateTime heureArrivee;

    /** Deux plages se chevauchent si chacune commence avant la fin de l'autre. */
    public boolean chevauche(LocalDateTime autreDebut, LocalDateTime autreFin) {
        return debut.isBefore(autreFin) && autreDebut.isBefore(fin);
    }
}
