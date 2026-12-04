package ma.dentalPro.service.patient.impl;

import java.util.List;

import lombok.AllArgsConstructor;

import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;

import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.response.AntecedentDto;

import ma.dentalPro.repository.api.patient.AntecedentRepo;

import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.shared.exception.ServiceException;

/**
 * Service de gestion des antécédents médicaux.
 * Les opérations médicales sont réservées au médecin.
 */
@AllArgsConstructor
public class AntecedentServiceImpl
        implements AntecedentService {

    private final AntecedentRepo antecedentRepo;

    // Récupérer tous les antécédents

    @Override
    public List<AntecedentDto> findAll() {

        PatientAccess.requireClinical();

        return antecedentRepo.findAll()

                .stream()

                .map(PatientDtoMapper::toAntecedent)

                .toList();
    }

    // Récupérer les antécédents actifs

    @Override
    public List<AntecedentDto> findAvailable() {

        PatientAccess.requireClinical();

        return antecedentRepo.findActifs()

                .stream()

                .map(PatientDtoMapper::toAntecedent)

                .toList();
    }

    // Rechercher les antécédents par type

    @Override
    public List<AntecedentDto> findByType(
            TypeAntecedent type
    ) {

        PatientAccess.requireClinical();

        if (type == null) {

            throw new ServiceException(
                    "Le type d'antécédent est obligatoire"
            );
        }

        return antecedentRepo.findByType(type)

                .stream()

                .map(PatientDtoMapper::toAntecedent)

                .toList();
    }

    // Ajouter un antécédent médical

    @Override
    public AntecedentDto save(
            AntecedentDto dto
    ) {

        PatientAccess.requireClinical();

        validateAntecedent(dto);

        var antecedent =
                PatientDtoMapper.toAntecedent(dto);

        antecedent.setIdAntecedent(null);

        var saved =
                antecedentRepo.save(antecedent);

        if (saved == null) {

            throw new ServiceException(
                    "Impossible d'enregistrer l'antécédent"
            );
        }

        return PatientDtoMapper.toAntecedent(saved);
    }

    // Modifier un antécédent médical

    @Override
    public boolean update(
            AntecedentDto dto
    ) {

        PatientAccess.requireClinical();

        validateAntecedent(dto);

        requireId(

                dto.id(),

                "L'identifiant de l'antécédent est obligatoire"
        );

        var existing =
                antecedentRepo.findById(dto.id());

        if (existing == null) {

            throw new ServiceException(
                    "Antécédent introuvable"
            );
        }

        return antecedentRepo.update(

                PatientDtoMapper.toAntecedent(dto)
        );
    }

    // Supprimer un antécédent médical

    @Override
    public boolean deleteById(Long id) {

        PatientAccess.requireClinical();

        requireId(

                id,

                "L'identifiant de l'antécédent est obligatoire"
        );

        return antecedentRepo.deleteById(id);
    }

    // Récupérer les antécédents d'un patient

    @Override
    public List<AntecedentDto> findByPatientId(
            Long patientId
    ) {

        PatientAccess.requireClinical();

        requireId(

                patientId,

                "L'identifiant du patient est obligatoire"
        );

        return antecedentRepo.findByPatientId(patientId)

                .stream()

                .map(PatientDtoMapper::toAntecedent)

                .toList();
    }

    // Résoudre les identifiants des antécédents actifs

    @Override
    public List<Antecedent> resolveActive(
            List<Long> ids
    ) {

        PatientAccess.requireAdministrative();

        // Autoriser une liste vide lors de
        // l'enregistrement administratif d'un patient.

        if (ids == null || ids.isEmpty()) {

            return List.of();
        }

        // Une liste non vide nécessite
        // obligatoirement un accès médical.

        PatientAccess.requireClinical();

        return ids.stream()

                .distinct()

                .map(id -> {

                    requireId(

                            id,

                            "Un identifiant d'antécédent est invalide"
                    );

                    var antecedent =
                            antecedentRepo.findById(id);

                    if (antecedent == null
                            || !antecedent.isActif()) {

                        throw new ServiceException(
                                "Antécédent actif introuvable : "
                                        + id
                        );
                    }

                    return antecedent;
                })

                .toList();
    }

    // Modifier les antécédents associés à un patient

    @Override
    public void replaceForPatient(

            Long patientId,

            List<Antecedent> antecedents

    ) {

        PatientAccess.requireClinical();

        requireId(

                patientId,

                "L'identifiant du patient est obligatoire"
        );

        List<Long> ids = antecedents == null

                ? List.of()

                : antecedents.stream()

                .map(antecedent -> {

                    if (antecedent == null) {

                        throw new ServiceException(
                                "Antécédent invalide"
                        );
                    }

                    return antecedent.getIdAntecedent();
                })

                .toList();

        // Vérifier les antécédents dans la base
        // avant de modifier leurs associations.

        List<Antecedent> validatedAntecedents =
                resolveActive(ids);

        antecedentRepo.replaceForPatient(

                patientId,

                validatedAntecedents
        );
    }

    // Validation des informations d'un antécédent

    private void validateAntecedent(
            AntecedentDto dto
    ) {

        if (dto == null) {

            throw new ServiceException(
                    "L'antécédent est obligatoire"
            );
        }

        if (dto.code() == null
                || dto.code().isBlank()) {

            throw new ServiceException(
                    "Le code de l'antécédent est obligatoire"
            );
        }

        if (dto.libelle() == null
                || dto.libelle().isBlank()) {

            throw new ServiceException(
                    "Le libellé de l'antécédent est obligatoire"
            );
        }

        if (dto.type() == null) {

            throw new ServiceException(
                    "Le type d'antécédent est obligatoire"
            );
        }

        if (dto.priorite() == null) {

            throw new ServiceException(
                    "La priorité de l'antécédent est obligatoire"
            );
        }
    }

    // Validation des identifiants

    private void requireId(
            Long id,
            String message
    ) {

        if (id == null || id <= 0) {

            throw new ServiceException(message);
        }
    }
}