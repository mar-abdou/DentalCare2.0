package ma.dentalPro.service.patient.impl;

import lombok.AllArgsConstructor;

import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.domain.users.Medecin;

import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;

import ma.dentalPro.repository.api.patient.DossierMedicalRepo;

import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.shared.exception.ServiceException;

/**
 * Service responsable de la création,
 * de la consultation et de la modification
 * du dossier médical du patient.
 */
@AllArgsConstructor
public class DossierMedicalServiceImpl
        implements DossierMedicalService {

    private final DossierMedicalRepo dossierRepo;

    // ==========================================
    // CONSULTATION DU DOSSIER MÉDICAL
    // ==========================================

    @Override
    public DossierMedicalDto findByPatientId(
            Long patientId
    ) {

        // Accès réservé au médecin

        PatientAccess.requireClinical();

        requireId(
                patientId,
                "L'identifiant du patient est obligatoire"
        );

        // Recherche du dossier médical

        var dossier =
                dossierRepo.findByPatientId(patientId);

        if (dossier == null) {

            throw new ServiceException(
                    "Aucun dossier médical trouvé pour ce patient"
            );
        }

        // Conversion vers le DTO

        return PatientDtoMapper.toDossier(dossier);
    }

    // ==========================================
    // CRÉATION AUTOMATIQUE DU DOSSIER INITIAL
    // ==========================================

    @Override
    public DossierMedical createInitialDossier(
            Patient patient,
            Long medecinId
    ) {

        // Le médecin et la secrétaire peuvent
        // enregistrer un nouveau patient.

        PatientAccess.requireAdministrative();

        // Vérification du patient

        if (patient == null) {

            throw new ServiceException(
                    "Le patient est obligatoire"
            );
        }

        requireId(

                patient.getIdPatient(),

                "Le patient doit être enregistré avant "
                        + "la création de son dossier"
        );

        // Interdire la création d'un dossier
        // pour un patient archivé

        if (patient.isArchive()) {

            throw new ServiceException(
                    "Impossible de créer un dossier "
                            + "pour un patient archivé"
            );
        }

        // Vérifier si un dossier existe déjà

        var existingDossier =
                dossierRepo.findByPatientId(
                        patient.getIdPatient()
                );

        if (existingDossier != null) {

            throw new ServiceException(
                    "Ce patient possède déjà un dossier médical"
            );
        }

        // Création de la référence du médecin

        Medecin medecin =
                medecinReference(medecinId);

        // Initialisation automatique du dossier

        patient.initialiserDossierMedical(medecin);

        var dossier =
                patient.getDossierMedical();

        if (dossier == null) {

            throw new ServiceException(
                    "Impossible d'initialiser le dossier médical"
            );
        }

        // Association du dossier au patient

        dossier.setPatientProprietaire(patient);

        // Association du médecin créateur

        dossier.setMedecinCreateur(medecin);

        // Enregistrement dans la base de données

        var savedDossier =
                dossierRepo.save(dossier);

        if (savedDossier == null) {

            throw new ServiceException(
                    "Échec de l'enregistrement du dossier médical"
            );
        }

        // Association du dossier enregistré au patient

        patient.setDossierMedical(savedDossier);

        return savedDossier;
    }

    // ==========================================
    // MODIFICATION DU DOSSIER MÉDICAL
    // ==========================================

    @Override
    public boolean update(
            DossierMedicalUpdateRequest request
    ) {

        // Modification réservée au médecin

        PatientAccess.requireClinical();

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire du dossier médical est obligatoire"
            );
        }

        // Vérification de l'identifiant

        requireId(

                request.idDossier(),

                "L'identifiant du dossier médical est obligatoire"
        );

        // Recherche du dossier existant

        var dossier =
                dossierRepo.findById(
                        request.idDossier()
                );

        if (dossier == null) {

            throw new ServiceException(
                    "Dossier médical introuvable"
            );
        }

        // Vérification du statut du patient

        var patient =
                dossier.getPatientProprietaire();

        if (patient != null && patient.isArchive()) {

            throw new ServiceException(
                    "Impossible de modifier le dossier "
                            + "d'un patient archivé"
            );
        }

        // Vérification du numéro du dossier

        if (request.numeroDossier() == null

                || request.numeroDossier().isBlank()) {

            throw new ServiceException(
                    "Le numéro du dossier est obligatoire"
            );
        }

        String numeroDossier =
                request.numeroDossier().trim();

        // Modification du numéro du dossier

        dossier.setNumeroDossier(numeroDossier);

        // Modification du médecin associé

        if (request.medecinCreateurId() != null) {

            dossier.setMedecinCreateur(

                    medecinReference(
                            request.medecinCreateurId()
                    )
            );
        }

        // Enregistrement des modifications

        return dossierRepo.update(dossier);
    }

    // ==========================================
    // RÉFÉRENCE DU MÉDECIN
    // ==========================================

    private Medecin medecinReference(
            Long id
    ) {

        // Le médecin reste facultatif
        // selon le fonctionnement actuel du projet.

        if (id == null) {

            return null;
        }

        requireId(

                id,

                "L'identifiant du médecin est invalide"
        );

        var medecin = new Medecin();

        medecin.setId(id);

        return medecin;
    }

    // ==========================================
    // VALIDATION DES IDENTIFIANTS
    // ==========================================

    private void requireId(
            Long id,
            String message
    ) {

        if (id == null || id <= 0) {

            throw new ServiceException(message);
        }
    }
}