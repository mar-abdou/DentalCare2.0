package ma.dentalPro.service.patient.api;

import java.util.List;

import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.SortDirection;

import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

public interface PatientService {

    // Afficher tous les patients actifs
    List<PatientSummaryDto> findAll();

    // Trier les patients par nom
    List<PatientSummaryDto> getPatientsSortedByName();

    // Consulter les détails d'un patient
    PatientDetailsDto findById(Long idPatient);

    // Modifier les informations d'un patient
    PatientDetailsDto update(
            PatientUpdateRequest request
    );

    // Archiver un patient
    boolean deleteById(Long idPatient);

    // Restaurer un patient archivé
    boolean restore(Long idPatient);

    // Afficher les patients archivés
    List<PatientSummaryDto> findArchived();

    // Rechercher un patient
    List<PatientSummaryDto> findByNomLike(String nom);

    // Pagination des résultats
    PatientPageDto findPage(
            int page,
            int pageSize,
            String recherche
    );

    // Pagination avec tri et regroupement
    PatientPageDto findPage(
            int page,
            int pageSize,
            String recherche,
            PatientSortField sortField,
            SortDirection direction,
            PatientGroupField groupField
    );
}