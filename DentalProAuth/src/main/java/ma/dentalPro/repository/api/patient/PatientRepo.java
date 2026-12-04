package ma.dentalPro.repository.api.patient;

import java.util.List;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.repository.api.CrudRepo;

public interface PatientRepo
        extends CrudRepo<Patient, Long> {

    List<Patient> findByNomLike(String mc);

    List<Patient> findArchived();

    boolean restore(Long id);
}