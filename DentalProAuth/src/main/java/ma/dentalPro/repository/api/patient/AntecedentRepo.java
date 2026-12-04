package ma.dentalPro.repository.api.patient;

import java.util.Collection;
import java.util.List;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.repository.api.CrudRepo;

/** Accès au référentiel des antécédents et aux choix des patients. */
public interface AntecedentRepo extends CrudRepo<Antecedent, Long> {

    List<Antecedent> findActifs();

    List<Antecedent> findByType(TypeAntecedent type);

    List<Antecedent> findByPatientId(Long patientId);

    void replaceForPatient(Long patientId, Collection<Antecedent> antecedents);
}
