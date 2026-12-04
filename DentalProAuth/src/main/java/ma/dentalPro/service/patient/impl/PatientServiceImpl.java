package ma.dentalPro.service.patient.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.AllArgsConstructor;

import ma.dentalPro.domain.patient.Patient;

import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;

import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.SortDirection;

import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

import ma.dentalPro.repository.api.patient.PatientRepo;

import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientService;

import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/**
 * Service de gestion des patients
 * et de leurs informations administratives.
 */
@AllArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientRepo patientRepo;

    private final AntecedentService antecedentService;

    private final PatientFormValidator formValidator;

    private final JdbcTransactionManager transactionManager;

    // Récupérer tous les patients actifs

    @Override
    public List<PatientSummaryDto> findAll() {

        PatientAccess.requireAdministrative();

        return patientRepo.findAll()
                .stream()
                .map(PatientDtoMapper::toSummary)
                .toList();
    }

    // Récupérer les patients triés par nom

    @Override
    public List<PatientSummaryDto> getPatientsSortedByName() {

        PatientAccess.requireAdministrative();

        return patientRepo.findAll()
                .stream()
                .sorted(
                        comparatorFor(PatientSortField.NOM)
                                .thenComparing(
                                        Patient::getIdPatient
                                )
                )
                .map(PatientDtoMapper::toSummary)
                .toList();
    }

    // Consulter les détails d'un patient

    @Override
    public PatientDetailsDto findById(Long patientId) {

        PatientAccess.requireAdministrative();

        Patient patient =
                requireExistingPatient(patientId);

        return PatientDtoMapper.toDetails(
                patient,
                PatientAccess.isDoctor()
        );
    }

    // Modifier les informations d'un patient

    @Override
    public PatientDetailsDto update(
            PatientUpdateRequest request
    ) {

        PatientAccess.requireAdministrative();

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire patient est obligatoire"
            );
        }

        requireValid(
                formValidator.validate(request)
        );

        boolean clinicalAccess =
                PatientAccess.isDoctor();

        return transactionManager.execute(() -> {

            var patient = requireExistingPatient(
                    request.idPatient()
            );

            // Interdire la modification
            // d'un patient archivé

            if (patient.isArchive()) {

                throw new ServiceException(
                        "Ce patient est archivé. "
                                + "Veuillez le restaurer avant modification."
                );
            }

            // Conserver le groupe sanguin existant

            var originalBloodGroup =
                    patient.getGroupeSanguin();

            // Résolution des antécédents médicaux

            var antecedents = clinicalAccess

                    ? antecedentService.resolveActive(
                    request.antecedentIds()
            )

                    : List.copyOf(
                    patient.getAntecedents()
            );

            // Mise à jour des informations du patient

            PatientDtoMapper.apply(
                    request,
                    patient,
                    antecedents
            );

            // Empêcher la secrétaire de modifier
            // les informations médicales

            if (!clinicalAccess) {

                patient.setGroupeSanguin(
                        originalBloodGroup
                );
            }

            // Enregistrement des modifications

            if (!patientRepo.update(patient)) {

                throw new ServiceException(
                        "Impossible de modifier le patient : "
                                + request.idPatient()
                );
            }

            // Mise à jour des antécédents
            // réservée au médecin

            if (clinicalAccess) {

                antecedentService.replaceForPatient(
                        patient.getIdPatient(),
                        antecedents
                );
            }

            return PatientDtoMapper.toDetails(
                    patient,
                    clinicalAccess
            );
        });
    }

    // Archiver un patient

    @Override
    public boolean deleteById(Long patientId) {

        PatientAccess.requireAdministrative();

        requireId(
                patientId,
                "L'identifiant du patient est obligatoire"
        );

        return transactionManager.execute(() -> {

            var patient =
                    requireExistingPatient(patientId);

            if (patient.isArchive()) {

                return false;
            }

            // Archivage logique sans suppression définitive

            return patientRepo.deleteById(patientId);
        });
    }

    // Récupérer les patients archivés

    @Override
    public List<PatientSummaryDto> findArchived() {

        PatientAccess.requireAdministrative();

        return patientRepo.findArchived()
                .stream()
                .map(PatientDtoMapper::toSummary)
                .toList();
    }

    // Restaurer un patient archivé

    @Override
    public boolean restore(Long patientId) {

        PatientAccess.requireAdministrative();

        requireId(
                patientId,
                "L'identifiant du patient est obligatoire"
        );

        return transactionManager.execute(() -> {

            var patient =
                    requireExistingPatient(patientId);

            if (!patient.isArchive()) {

                return false;
            }

            return patientRepo.restore(patientId);
        });
    }

    // Recherche multicritère des patients
    // Nom, prénom, téléphone, CIN,
    // passeport, email et identifiant

    @Override
    public List<PatientSummaryDto> findByNomLike(
            String recherche
    ) {

        PatientAccess.requireAdministrative();

        String query = recherche == null

                ? ""

                : recherche.trim();

        return patientRepo.findByNomLike(query)
                .stream()
                .map(PatientDtoMapper::toSummary)
                .toList();
    }

    // Pagination simple

    @Override
    public PatientPageDto findPage(
            int page,
            int pageSize,
            String recherche
    ) {

        return findPage(

                page,

                pageSize,

                recherche,

                PatientSortField.NOM,

                SortDirection.ASCENDANT,

                PatientGroupField.AUCUN
        );
    }

    // Pagination avec recherche, tri et regroupement

    @Override
    public PatientPageDto findPage(

            int page,

            int pageSize,

            String recherche,

            PatientSortField sortField,

            SortDirection direction,

            PatientGroupField groupField

    ) {

        PatientAccess.requireAdministrative();

        // Sécurisation des paramètres

        int safePage = Math.max(0, page);

        int safeSize = pageSize <= 0

                ? 10

                : Math.min(pageSize, 100);

        // Récupération des patients actifs

        List<Patient> source =

                recherche == null
                        || recherche.isBlank()

                        ? patientRepo.findAll()

                        : patientRepo.findByNomLike(
                        recherche.trim()
                );

        // Définition du champ de tri

        PatientSortField effectiveSort =

                sortField == null

                        ? PatientSortField.NOM

                        : sortField;

        Comparator<Patient> comparator =
                comparatorFor(effectiveSort);

        // Sens du tri

        if (direction == SortDirection.DESCENDANT) {

            comparator = comparator.reversed();
        }

        // Tri stable par identifiant

        comparator = comparator.thenComparing(
                Patient::getIdPatient
        );

        // Définition du regroupement

        PatientGroupField effectiveGroup =

                groupField == null

                        ? PatientGroupField.AUCUN

                        : groupField;

        List<Patient> sorted;

        // Aucun regroupement

        if (effectiveGroup == PatientGroupField.AUCUN) {

            sorted = source.stream()
                    .sorted(comparator)
                    .toList();

        } else {

            // Regroupement par sexe ou ville

            Function<Patient, String> classifier =

                    effectiveGroup == PatientGroupField.SEXE

                            ? patient -> patient.getSexe() == null

                            ? "Non renseigné"

                            : patient.getSexe().name()

                            : patient -> city(
                            patient.getAdresse()
                    );

            var grouped = source.stream()
                    .collect(
                            Collectors.groupingBy(

                                    classifier,

                                    TreeMap::new,

                                    Collectors.toList()
                            )
                    );

            var finalComparator = comparator;

            sorted = grouped.values()
                    .stream()
                    .flatMap(
                            group -> group.stream()
                                    .sorted(finalComparator)
                    )
                    .toList();
        }

        // Nombre total de patients

        int total = sorted.size();

        // Calcul du nombre de pages

        int totalPages = total == 0

                ? 1

                : (int) Math.ceil(
                (double) total / safeSize
        );

        // Vérification de la page demandée

        int effectivePage = Math.min(
                safePage,
                totalPages - 1
        );

        // Extraction du contenu de la page

        List<PatientSummaryDto> content =
                sorted.stream()

                        .skip(
                                (long) effectivePage
                                        * safeSize
                        )

                        .limit(safeSize)

                        .map(
                                PatientDtoMapper::toSummary
                        )

                        .toList();

        return new PatientPageDto(

                content,

                effectivePage,

                safeSize,

                total,

                totalPages
        );
    }

    // Comparateurs utilisés pour le tri

    private Comparator<Patient> comparatorFor(
            PatientSortField field
    ) {

        return switch (field) {

            // Tri par âge

            case AGE -> Comparator.comparing(

                    Patient::getAge,

                    Comparator.nullsLast(
                            Comparator.naturalOrder()
                    )
            );

            // Tri par sexe

            case SEXE -> Comparator.comparing(

                    patient -> patient.getSexe() == null

                            ? ""

                            : patient.getSexe().name(),

                    String.CASE_INSENSITIVE_ORDER
            );

            // Tri par ville

            case VILLE -> Comparator.comparing(

                    patient -> city(
                            patient.getAdresse()
                    ),

                    String.CASE_INSENSITIVE_ORDER
            );

            // Tri par email

            case EMAIL -> Comparator.comparing(

                    Patient::getEmail,

                    Comparator.nullsLast(
                            String.CASE_INSENSITIVE_ORDER
                    )
            );

            // Tri par nom complet

            case NOM -> Comparator.comparing(

                    Patient::getNomComplet,

                    Comparator.nullsLast(
                            String.CASE_INSENSITIVE_ORDER
                    )
            );
        };
    }

    // Extraction de la ville depuis l'adresse

    private String city(String address) {

        if (address == null || address.isBlank()) {

            return "Non renseignée";
        }

        String[] parts = address.split(",");

        if (parts.length == 0) {

            return "Non renseignée";
        }

        String city = parts[parts.length - 1].trim();

        return city.isBlank()

                ? "Non renseignée"

                : city;
    }

    // Vérifier l'existence d'un patient

    private Patient requireExistingPatient(
            Long patientId
    ) {

        requireId(
                patientId,
                "L'identifiant du patient est obligatoire"
        );

        Patient patient =
                patientRepo.findById(patientId);

        if (patient == null) {

            throw new ServiceException(
                    "Patient introuvable : "
                            + patientId
            );
        }

        return patient;
    }

    // Vérifier les erreurs de validation

    private void requireValid(
            Map<String, String> errors
    ) {

        if (!errors.isEmpty()) {

            throw new ServiceException(

                    String.join(
                            " | ",
                            errors.values()
                    )
            );
        }
    }

    // Vérifier la validité d'un identifiant

    private void requireId(
            Long id,
            String message
    ) {

        if (id == null || id <= 0) {

            throw new ServiceException(message);
        }
    }
}