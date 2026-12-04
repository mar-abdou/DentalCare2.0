package ma.dentalPro.service.patient.api;

import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;

/** Cas d'utilisation du dossier médical. */
public interface DossierMedicalService {

    DossierMedicalDto findByPatientId(Long idPatient);
    DossierMedical createInitialDossier(Patient patient, Long medecinCreateurId);
    boolean update(DossierMedicalUpdateRequest request);
}
