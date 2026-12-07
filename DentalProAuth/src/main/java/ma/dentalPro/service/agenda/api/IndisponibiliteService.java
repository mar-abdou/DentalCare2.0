package ma.dentalPro.service.agenda.api;

import java.util.List;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;

/** Cas d'utilisation des indisponibilités du médecin (BF-16). */
public interface IndisponibiliteService {

    /** Déclare une indisponibilité et retourne les RDV existants à déplacer. */
    IndisponibiliteResultDto declarer(IndisponibiliteCreateRequest request);

    List<IndisponibiliteDto> lister(Long idMedecin);

    boolean supprimer(Long idIndisponibilite);
}