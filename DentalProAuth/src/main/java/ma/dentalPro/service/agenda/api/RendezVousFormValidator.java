package ma.dentalPro.service.agenda.api;

import java.util.Map;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;

/**
 * Valide les formulaires de l'agenda. Retourne une map champ → message d'erreur,
 * vide si tout est valide (même principe que PatientFormValidator).
 */
public interface RendezVousFormValidator {

    Map<String, String> validate(RendezVousCreateRequest request);

    Map<String, String> validate(RendezVousUpdateRequest request);

    Map<String, String> validate(IndisponibiliteCreateRequest request);
}