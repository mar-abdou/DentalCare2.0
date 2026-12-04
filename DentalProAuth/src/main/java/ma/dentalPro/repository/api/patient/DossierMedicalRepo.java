package ma.dentalPro.repository.api.patient;

import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.repository.api.CrudRepo;

/** Accès aux dossiers médicaux, liés en un-à-un aux patients. */
public interface DossierMedicalRepo extends CrudRepo<DossierMedical, Long> {

    DossierMedical findByPatientId(Long patientId);

    DossierMedical findByPatient(Patient patient);
}
