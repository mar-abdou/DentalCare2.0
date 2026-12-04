package ma.dentalPro.service.patient.impl;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;

import ma.dentalPro.domain.enums.GroupeSanguin;

import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;

import ma.dentalPro.repository.api.patient.PatientRepo;

import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientRegistrationService;

import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/**
 * Service responsable de l'enregistrement
 * d'un nouveau patient et de son dossier initial.
 */
@AllArgsConstructor
public class PatientRegistrationServiceImpl
        implements PatientRegistrationService {

    private final PatientRepo patientRepo;

    private final AntecedentService antecedentService;

    private final DossierMedicalService dossierMedicalService;

    private final PatientFormValidator formValidator;

    private final JdbcTransactionManager transactionManager;

    // Enregistrement d'un nouveau patient

    @Override
    public PatientDetailsDto register(
            PatientCreateRequest request
    ) {

        // Vérification des droits d'accès

        PatientAccess.requireAdministrative();

        // Vérification du formulaire

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire patient est obligatoire"
            );
        }

        requireValid(
                formValidator.validate(request)
        );

        // Vérification du rôle de l'utilisateur

        boolean clinicalAccess =
                PatientAccess.isDoctor();

        // Exécution dans une transaction JDBC

        return transactionManager.execute(() -> {

            // Résolution des antécédents médicaux
            // uniquement pour le médecin

            var antecedents =
                    antecedentService.resolveActive(

                            clinicalAccess
                                    ? request.antecedentIds()
                                    : List.of()
                    );

            // Conversion du DTO en entité Patient

            var patient = PatientDtoMapper.toPatient(
                    request,
                    antecedents,
                    null
            );

            // Protection des informations médicales

            if (!clinicalAccess) {

                patient.setGroupeSanguin(
                        GroupeSanguin.INCONNU
                );
            }

            // Normalisation des documents d'identité

            patient.setCin(
                    normalize(request.cin())
            );

            patient.setPasseport(
                    normalize(request.passeport())
            );

            // Un nouveau patient est actif par défaut

            patient.setArchive(false);

            // Enregistrement du patient

            patientRepo.save(patient);

            // Vérification de l'identifiant généré

            if (patient.getIdPatient() == null
                    || patient.getIdPatient() <= 0) {

                throw new ServiceException(
                        "Impossible de récupérer "
                                + "l'identifiant du nouveau patient"
                );
            }

            // Création automatique du dossier initial

            var dossier =
                    dossierMedicalService.createInitialDossier(

                            patient,

                            request.medecinCreateurId()
                    );

            // Vérification de la création du dossier

            if (dossier == null) {

                throw new ServiceException(
                        "Impossible de créer "
                                + "le dossier initial du patient"
                );
            }

            // Association du dossier au patient

            patient.setDossierMedical(dossier);

            // Enregistrement des antécédents
            // uniquement si l'utilisateur est médecin

            if (clinicalAccess) {

                antecedentService.replaceForPatient(

                        patient.getIdPatient(),

                        antecedents
                );

                patient.chargerAntecedents(
                        antecedents
                );

            } else {

                patient.chargerAntecedents(
                        List.of()
                );
            }

            // Retourner les informations autorisées
            // selon le rôle de l'utilisateur

            return PatientDtoMapper.toDetails(

                    patient,

                    clinicalAccess
            );
        });
    }

    // Vérification des erreurs de validation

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

    // Normalisation des champs facultatifs

    private String normalize(String value) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }
}