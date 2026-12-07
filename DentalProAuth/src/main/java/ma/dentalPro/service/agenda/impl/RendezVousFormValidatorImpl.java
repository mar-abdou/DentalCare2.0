package ma.dentalPro.service.agenda.impl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.service.agenda.api.RendezVousFormValidator;

/** Validation sans dépendance Swing, réutilisable par toute interface. */
public class RendezVousFormValidatorImpl implements RendezVousFormValidator {

    private static final int MOTIF_RDV_MAX = 255;
    private static final int MOTIF_INDISPO_MAX = 150;

    @Override
    public Map<String, String> validate(RendezVousCreateRequest request) {
        if (request == null) return Map.of("_global", "Le formulaire est obligatoire");
        var errors = new LinkedHashMap<String, String>();
        requireId(errors, "idPatient", request.idPatient(), "Le patient est obligatoire");
        requireId(errors, "idMedecin", request.idMedecin(), "Le médecin est obligatoire");
        validatePlage(errors, request.debut(), request.fin());
        validateMotif(errors, request.motif(), MOTIF_RDV_MAX);
        return errors;
    }

    @Override
    public Map<String, String> validate(RendezVousUpdateRequest request) {
        if (request == null) return Map.of("_global", "Le formulaire est obligatoire");
        var errors = new LinkedHashMap<String, String>();
        requireId(errors, "idRdv", request.idRdv(), "Rendez-vous invalide");
        requireId(errors, "idMedecin", request.idMedecin(), "Le médecin est obligatoire");
        validatePlage(errors, request.debut(), request.fin());
        validateMotif(errors, request.motif(), MOTIF_RDV_MAX);
        return errors;
    }

    @Override
    public Map<String, String> validate(IndisponibiliteCreateRequest request) {
        if (request == null) return Map.of("_global", "Le formulaire est obligatoire");
        var errors = new LinkedHashMap<String, String>();
        requireId(errors, "idMedecin", request.idMedecin(), "Le médecin est obligatoire");
        validatePlage(errors, request.debut(), request.fin());
        validateMotif(errors, request.motif(), MOTIF_INDISPO_MAX);
        return errors;
    }

    private void requireId(Map<String, String> errors, String champ, Long valeur, String message) {
        if (valeur == null || valeur <= 0) errors.put(champ, message);
    }

    private void validatePlage(Map<String, String> errors, LocalDateTime debut, LocalDateTime fin) {
        if (debut == null) errors.put("debut", "La date et l'heure de début sont obligatoires");
        if (fin == null) errors.put("fin", "La date et l'heure de fin sont obligatoires");
        if (debut != null && fin != null && !fin.isAfter(debut)) {
            errors.put("fin", "La fin doit être postérieure au début");
        }
    }

    private void validateMotif(Map<String, String> errors, String motif, int max) {
        if (motif != null && motif.length() > max) {
            errors.put("motif", "Le motif ne doit pas dépasser " + max + " caractères");
        }
    }
}