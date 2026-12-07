package ma.dentalPro.service.agenda.api;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;

/** Cas d'utilisation des rendez-vous (BF-15, BF-17, BF-18). */
public interface RendezVousService {

    /** Planifie un rendez-vous sans conflit ni indisponibilité. */
    RendezVousDto planifier(RendezVousCreateRequest request);

    /** Modifie ou déplace un rendez-vous (PLANIFIE ou CONFIRME uniquement). */
    RendezVousDto modifier(RendezVousUpdateRequest request);

    /** Confirme, annule, marque absent... selon les transitions autorisées. */
    RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut);

    /** Agenda d'un médecin sur une période. */
    List<RendezVousDto> consulterAgenda(Long idMedecin, LocalDateTime debut, LocalDateTime fin);

    RendezVousDto findById(Long idRdv);

    /** Médecins disponibles pour la planification. */
    List<MedecinOptionDto> listerMedecins();
}