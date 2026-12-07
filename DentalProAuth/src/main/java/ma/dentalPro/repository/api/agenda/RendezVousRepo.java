package ma.dentalPro.repository.api.agenda;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.agenda.RendezVous;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.repository.api.CrudRepo;
import ma.dentalPro.domain.users.Medecin;
/** Contrat d'accès aux données des rendez-vous. */
public interface RendezVousRepo extends CrudRepo<RendezVous, Long> {

    /** Rendez-vous d'un médecin qui touchent la période [debut, fin[ (tous statuts). */
    List<RendezVous> findByMedecinAndPeriode(Long idMedecin, LocalDateTime debut, LocalDateTime fin);

    /** Rendez-vous ACTIFS d'un médecin qui chevauchent la plage donnée. */
    List<RendezVous> findActifsChevauchant(Long idMedecin, LocalDateTime debut, LocalDateTime fin);

    /** Vrai si la plage est déjà occupée par un RDV actif (idRdvIgnore : RDV en cours de déplacement). */
    boolean existeConflit(Long idMedecin, LocalDateTime debut, LocalDateTime fin, Long idRdvIgnore);

    /** Patients ARRIVE du jour, triés par heure d'arrivée (file d'attente). */
    List<RendezVous> findFileAttente(Long idMedecin, LocalDate jour);

    /** Change le statut (et l'heure d'arrivée). */
    boolean updateStatut(Long idRdv, StatutRdv statut, LocalDateTime heureArrivee);

    /** Verrouille la ligne du médecin (SELECT ... FOR UPDATE). Vrai si le médecin existe. */
    boolean verrouillerMedecin(Long idMedecin);
    /** Tous les médecins du cabinet, triés par nom. */
    List<Medecin> findMedecins();
}