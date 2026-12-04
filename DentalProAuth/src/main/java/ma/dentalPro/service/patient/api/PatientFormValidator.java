package ma.dentalPro.service.patient.api;

import java.util.Map;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;

/** Valide les formulaires de création et de modification d'un patient. */
public interface PatientFormValidator {

    Map<String, String> validate(PatientCreateRequest request);

    Map<String, String> validate(PatientUpdateRequest request);
}
