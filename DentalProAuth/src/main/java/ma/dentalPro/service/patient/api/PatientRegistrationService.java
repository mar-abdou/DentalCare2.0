package ma.dentalPro.service.patient.api;

import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;

/** Orchestre l'enregistrement transactionnel complet d'un patient. */
public interface PatientRegistrationService {

    PatientDetailsDto register(PatientCreateRequest request);
}
