package ma.dentalPro.repository.api.agenda;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.agenda.Indisponibilite;
import ma.dentalPro.repository.api.CrudRepo;

/** Contrat d'accès aux données des indisponibilités des médecins. */
public interface IndisponibiliteRepo extends CrudRepo<Indisponibilite, Long> {

    List<Indisponibilite> findByMedecin(Long idMedecin);

    /** Indisponibilités d'un médecin qui touchent la période [debut, fin[. */
    List<Indisponibilite> findByMedecinAndPeriode(Long idMedecin, LocalDateTime debut, LocalDateTime fin);

    /** Vrai si la plage chevauche une indisponibilité du médecin. */
    boolean existeChevauchement(Long idMedecin, LocalDateTime debut, LocalDateTime fin);
}