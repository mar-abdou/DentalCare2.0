package ma.dentalPro.ui.modules.patient.controller.api;

import java.util.List;

import ma.dentalPro.dto.patient.request.*;
import ma.dentalPro.dto.patient.response.*;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface PatientController {

    // Afficher tous les patients
    void getAllPatients();

    // Ouvrir l'interface de gestion des patients
    void showPatients(UserPrincipal principal);

    // Charger une page de patients
    PatientPageDto loadPage(
            int page,
            String recherche
    );

    // Charger une page avec tri et regroupement
    PatientPageDto loadPage(
            int page,
            String recherche,
            PatientSortField sortField,
            SortDirection direction,
            PatientGroupField groupField
    );

    // Consulter les informations d'un patient
    PatientDetailsDto findById(Long idPatient);

    // Ajouter un nouveau patient
    PatientDetailsDto save(
            PatientCreateRequest request
    );

    // Modifier un patient
    PatientDetailsDto update(
            PatientUpdateRequest request
    );

    // Archiver un patient
    boolean delete(Long idPatient);

    // Restaurer un patient archivé
    boolean restore(Long idPatient);

    // Afficher les patients archivés
    List<PatientSummaryDto> findArchived();

    // Rechercher un patient
    List<PatientSummaryDto> findByNomLike(
            String nom
    );

    // Récupérer les antécédents disponibles
    List<AntecedentDto> getAntecedentsDisponibles();

    // Récupérer tous les antécédents
    List<AntecedentDto> getAllAntecedents();

    // Ajouter un antécédent
    AntecedentDto saveAntecedent(
            AntecedentDto antecedent
    );

    // Modifier un antécédent
    boolean updateAntecedent(
            AntecedentDto antecedent
    );

    // Supprimer un antécédent
    boolean deleteAntecedent(Long idAntecedent);

    // Consulter le dossier médical
    DossierMedicalDto getDossierMedical(
            Long idPatient
    );

    // Modifier le dossier médical
    boolean updateDossierMedical(
            DossierMedicalUpdateRequest request
    );
}