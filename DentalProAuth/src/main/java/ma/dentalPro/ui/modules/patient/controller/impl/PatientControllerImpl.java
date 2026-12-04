package ma.dentalPro.ui.modules.patient.controller.impl;

import java.util.List;
import javax.swing.SwingUtilities;

import lombok.AllArgsConstructor;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;

import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.SortDirection;

import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

import ma.dentalPro.dto.security.authentication.UserPrincipal;

import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;

import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.ServiceException;

import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.view.PatientWorkspaceFrame;

/**
 * Contrôleur du module de gestion des patients.
 *
 * Assure la communication entre les interfaces
 * graphiques Swing et les services métier.
 */
@AllArgsConstructor
public class PatientControllerImpl
        implements PatientController {

    private final PatientService service;

    private final PatientRegistrationService registrationService;

    private final AntecedentService antecedentService;

    private final DossierMedicalService dossierMedicalService;

    private static final int PAGE_SIZE = 10;

    // ==========================================
    // GESTION DES PATIENTS
    // ==========================================

    // Récupérer les patients

    @Override
    public void getAllPatients() {

        requireAdministrative();

        // Ne pas afficher les données personnelles
        // des patients dans la console.

        service.getPatientsSortedByName();
    }

    // Ouvrir l'interface de gestion des patients

    @Override
    public void showPatients(UserPrincipal principal) {

        requireAdministrative();

        if (principal == null) {

            throw new IllegalArgumentException(
                    "La session utilisateur est obligatoire"
            );
        }

        var currentPrincipal = getCurrentPrincipal();

        if (!currentPrincipal.equals(principal)) {

            throw new ServiceException(
                    "La session utilisateur est invalide"
            );
        }

        SwingUtilities.invokeLater(() -> {

            requireAdministrative();

            var activePrincipal = getCurrentPrincipal();

            if (!principal.equals(activePrincipal)) {

                return;
            }

            new PatientWorkspaceFrame(
                    this,
                    activePrincipal
            ).setVisible(true);
        });
    }

    // Charger une page de patients

    @Override
    public PatientPageDto loadPage(
            int page,
            String recherche
    ) {

        requireAdministrative();

        return service.findPage(

                Math.max(0, page),

                PAGE_SIZE,

                normalizeSearch(recherche)
        );
    }

    // Charger une page avec tri et regroupement

    @Override
    public PatientPageDto loadPage(

            int page,

            String recherche,

            PatientSortField sortField,

            SortDirection direction,

            PatientGroupField groupField

    ) {

        requireAdministrative();

        return service.findPage(

                Math.max(0, page),

                PAGE_SIZE,

                normalizeSearch(recherche),

                sortField,

                direction,

                groupField
        );
    }

    // Consulter les détails d'un patient

    @Override
    public PatientDetailsDto findById(
            Long idPatient
    ) {

        requireAdministrative();

        requireId(
                idPatient,
                "L'identifiant du patient est invalide"
        );

        return service.findById(idPatient);
    }

    // Ajouter un nouveau patient

    @Override
    public PatientDetailsDto save(
            PatientCreateRequest request
    ) {

        requireAdministrative();

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire patient est obligatoire"
            );
        }

        return registrationService.register(request);
    }

    // Modifier un patient

    @Override
    public PatientDetailsDto update(
            PatientUpdateRequest request
    ) {

        requireAdministrative();

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire de modification est obligatoire"
            );
        }

        return service.update(request);
    }

    // Archiver un patient

    @Override
    public boolean delete(Long idPatient) {

        requireAdministrative();

        requireId(
                idPatient,
                "L'identifiant du patient est invalide"
        );

        // Archivage logique et non suppression définitive

        return service.deleteById(idPatient);
    }

    // Restaurer un patient archivé

    @Override
    public boolean restore(Long idPatient) {

        requireAdministrative();

        requireId(
                idPatient,
                "L'identifiant du patient est invalide"
        );

        return service.restore(idPatient);
    }

    // Récupérer les patients archivés

    @Override
    public List<PatientSummaryDto> findArchived() {

        requireAdministrative();

        return service.findArchived();
    }

    // Recherche multicritère

    @Override
    public List<PatientSummaryDto> findByNomLike(
            String recherche
    ) {

        requireAdministrative();

        return service.findByNomLike(
                normalizeSearch(recherche)
        );
    }

    // ==========================================
    // GESTION DES ANTÉCÉDENTS MÉDICAUX
    // ==========================================

    // Récupérer les antécédents disponibles

    @Override
    public List<AntecedentDto> getAntecedentsDisponibles() {

        requireAdministrative();

        // Le formulaire administratif peut demander
        // cette liste sans afficher les antécédents.

        if (!isDoctor()) {

            return List.of();
        }

        return antecedentService.findAvailable();
    }

    // Récupérer tous les antécédents

    @Override
    public List<AntecedentDto> getAllAntecedents() {

        requireClinical();

        return antecedentService.findAll();
    }

    // Ajouter un antécédent médical

    @Override
    public AntecedentDto saveAntecedent(
            AntecedentDto antecedent
    ) {

        requireClinical();

        if (antecedent == null) {

            throw new ServiceException(
                    "L'antécédent est obligatoire"
            );
        }

        return antecedentService.save(antecedent);
    }

    // Modifier un antécédent médical

    @Override
    public boolean updateAntecedent(
            AntecedentDto antecedent
    ) {

        requireClinical();

        if (antecedent == null) {

            throw new ServiceException(
                    "L'antécédent est obligatoire"
            );
        }

        requireId(

                antecedent.id(),

                "L'identifiant de l'antécédent est invalide"
        );

        return antecedentService.update(antecedent);
    }

    // Supprimer un antécédent médical

    @Override
    public boolean deleteAntecedent(
            Long idAntecedent
    ) {

        requireClinical();

        requireId(

                idAntecedent,

                "L'identifiant de l'antécédent est invalide"
        );

        return antecedentService.deleteById(
                idAntecedent
        );
    }

    // ==========================================
    // GESTION DU DOSSIER MÉDICAL
    // ==========================================

    // Consulter le dossier médical d'un patient

    @Override
    public DossierMedicalDto getDossierMedical(
            Long idPatient
    ) {

        requireClinical();

        requireId(

                idPatient,

                "L'identifiant du patient est invalide"
        );

        return dossierMedicalService.findByPatientId(
                idPatient
        );
    }

    // Modifier le dossier médical

    @Override
    public boolean updateDossierMedical(
            DossierMedicalUpdateRequest request
    ) {

        requireClinical();

        if (request == null) {

            throw new ServiceException(
                    "Le formulaire du dossier médical est obligatoire"
            );
        }

        return dossierMedicalService.update(request);
    }

    // ==========================================
    // CONTRÔLE DES DROITS D'ACCÈS
    // ==========================================

    // Récupérer l'utilisateur authentifié

    private UserPrincipal getCurrentPrincipal() {

        return ApplicationContext

                .getInstance()

                .getBean(AuthService.class)

                .getCurrentPrincipal();
    }

    // Vérifier si l'utilisateur est médecin

    private boolean isDoctor() {

        var principal = getCurrentPrincipal();

        return principal != null

                && principal.role() == RoleType.MEDECIN;
    }

    // Autoriser les opérations administratives
    // pour le médecin et la secrétaire

    private void requireAdministrative() {

        var principal = getCurrentPrincipal();

        if (principal == null) {

            throw new ServiceException(
                    "Vous devez être authentifié"
            );
        }

        if (principal.role() != RoleType.MEDECIN

                && principal.role() != RoleType.SECRETAIRE) {

            throw new ServiceException(
                    "Accès au module patient non autorisé"
            );
        }
    }

    // Réserver les opérations médicales au médecin

    private void requireClinical() {

        if (!isDoctor()) {

            throw new ServiceException(
                    "Accès médical réservé au médecin"
            );
        }
    }

    // ==========================================
    // MÉTHODES UTILITAIRES
    // ==========================================

    // Vérifier un identifiant

    private void requireId(
            Long id,
            String message
    ) {

        if (id == null || id <= 0) {

            throw new ServiceException(message);
        }
    }

    // Normaliser le texte de recherche

    private String normalizeSearch(
            String recherche
    ) {

        return recherche == null

                ? ""

                : recherche.trim();
    }
}