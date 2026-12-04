package ma.dentalPro.dto.patient.mapper;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;

import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.domain.users.Medecin;

import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;

import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

/**
 * Convertit les entités du module patient
 * en DTO et inversement.
 */
public final class PatientDtoMapper {

    private PatientDtoMapper() {
    }

    // Conversion du DTO de création en entité Patient

    public static Patient toPatient(
            PatientCreateRequest request,
            Collection<Antecedent> antecedents,
            Medecin medecinCreateur
    ) {

        var patient = new Patient();

        applyCommonFields(
                patient,
                request.nom(),
                request.prenom(),
                request.age(),
                request.dateNaissance(),
                request.sexe(),
                request.cin(),
                request.telephone(),
                request.email(),
                request.adresse(),
                request.profession(),
                request.groupeSanguin(),
                request.mutuelle(),
                request.numeroAssurance(),
                request.contactUrgenceNom(),
                request.contactUrgenceTelephone()
        );

        // Numéro de passeport

        patient.setPasseport(
                normalize(request.passeport())
        );

        // Un nouveau patient est actif par défaut

        patient.setArchive(false);

        // Initialisation des antécédents

        patient.chargerAntecedents(
                antecedents == null
                        ? List.of()
                        : antecedents
        );

        // Création automatique du dossier médical

        patient.initialiserDossierMedical(
                medecinCreateur
        );

        return patient;
    }

    // Mise à jour d'un patient existant

    public static void apply(
            PatientUpdateRequest request,
            Patient patient,
            Collection<Antecedent> antecedents
    ) {

        applyCommonFields(
                patient,
                request.nom(),
                request.prenom(),
                request.age(),
                request.dateNaissance(),
                request.sexe(),
                request.cin(),
                request.telephone(),
                request.email(),
                request.adresse(),
                request.profession(),
                request.groupeSanguin() == null
                        ? patient.getGroupeSanguin()
                        : request.groupeSanguin(),
                request.mutuelle(),
                request.numeroAssurance(),
                request.contactUrgenceNom(),
                request.contactUrgenceTelephone()
        );

        // Mise à jour du passeport

        if (request.passeport() != null) {

            patient.setPasseport(
                    normalize(request.passeport())
            );
        }

        // Mise à jour des antécédents uniquement
        // lorsqu'une collection est fournie

        if (antecedents != null) {

            patient.chargerAntecedents(antecedents);
        }
    }

    // Conversion vers le DTO de la liste des patients

    public static PatientSummaryDto toSummary(
            Patient patient
    ) {

        var dossier = patient.getDossierMedical();

        return new PatientSummaryDto(

                patient.getIdPatient(),

                patient.getNomComplet(),

                patient.getAge(),

                patient.getTelephone(),

                patient.getEmail(),

                dossier == null
                        ? null
                        : dossier.getNumeroDossier(),

                patient.getSexe(),

                extractCity(patient.getAdresse())
        );
    }

    // Extraction de la ville depuis l'adresse

    private static String extractCity(
            String address
    ) {

        if (address == null || address.isBlank()) {

            return "Non renseignée";
        }

        var parts = address.split(",");

        if (parts.length == 0) {

            return "Non renseignée";
        }

        return parts[parts.length - 1].trim();
    }

    // Conversion vers la fiche détaillée du patient

    public static PatientDetailsDto toDetails(
            Patient patient
    ) {

        // Par défaut, seules les données
        // administratives sont retournées.

        return toDetails(patient, false);
    }

    // Conversion avec contrôle des données cliniques

    public static PatientDetailsDto toDetails(
            Patient patient,
            boolean clinicalAccess
    ) {

        if (patient == null) {

            return null;
        }

        List<AntecedentDto> antecedents =
                clinicalAccess
                        ? patient.getAntecedents()
                        .stream()
                        .map(
                                PatientDtoMapper::toAntecedent
                        )
                        .toList()
                        : List.of();

        return new PatientDetailsDto(

                patient.getIdPatient(),

                patient.getNom(),

                patient.getPrenom(),

                patient.getNomComplet(),

                patient.getAge(),

                patient.getDateNaissance(),

                patient.getSexe(),

                patient.getCin(),

                patient.getTelephone(),

                patient.getEmail(),

                patient.getAdresse(),

                patient.getProfession(),

                // Groupe sanguin réservé au médecin

                clinicalAccess
                        ? patient.getGroupeSanguin()
                        : null,

                patient.getMutuelle(),

                patient.getNumeroAssurance(),

                patient.getContactUrgenceNom(),

                patient.getContactUrgenceTelephone(),

                // Dossier médical réservé au médecin

                clinicalAccess
                        ? toDossier(
                        patient.getDossierMedical()
                )
                        : null,

                // Antécédents autorisés

                antecedents,

                // Passeport

                patient.getPasseport(),

                // Statut d'archivage

                patient.isArchive()
        );
    }

    // Conversion d'un antécédent vers son DTO

    public static AntecedentDto toAntecedent(
            Antecedent antecedent
    ) {

        return new AntecedentDto(

                antecedent.getIdAntecedent(),

                antecedent.getCode(),

                antecedent.getType(),

                antecedent.getLibelle(),

                antecedent.getDescription(),

                antecedent.getPriorite(),

                antecedent.isActif()
        );
    }

    // Conversion d'un DTO vers une entité Antecedent

    public static Antecedent toAntecedent(
            AntecedentDto dto
    ) {

        return Antecedent.builder()

                .idAntecedent(dto.id())

                .code(dto.code())

                .type(dto.type())

                .libelle(dto.libelle())

                .description(dto.description())

                .priorite(dto.priorite())

                .actif(dto.actif())

                .build();
    }

    // Conversion du dossier médical vers son DTO

    public static DossierMedicalDto toDossier(
            DossierMedical dossier
    ) {

        if (dossier == null) {

            return null;
        }

        return new DossierMedicalDto(

                dossier.getIdDossier(),

                dossier.getNumeroDossier(),

                dossier.getPatientProprietaire() == null
                        ? null
                        : dossier.getPatientProprietaire()
                        .getIdPatient(),

                dossier.getMedecinCreateur() == null
                        ? null
                        : dossier.getMedecinCreateur()
                        .getId(),

                dossier.getDateCreation(),

                dossier.getDateDerniereMiseAJour()
        );
    }

    // Affectation des champs communs
    // à la création et à la modification

    private static void applyCommonFields(

            Patient patient,

            String nom,

            String prenom,

            Integer age,

            LocalDate dateNaissance,

            Sexe sexe,

            String cin,

            String telephone,

            String email,

            String adresse,

            String profession,

            GroupeSanguin groupeSanguin,

            String mutuelle,

            String numeroAssurance,

            String contactUrgenceNom,

            String contactUrgenceTelephone

    ) {

        patient.setNom(
                normalize(nom)
        );

        patient.setPrenom(
                normalize(prenom)
        );

        patient.setAge(age);

        patient.setDateNaissance(dateNaissance);

        patient.setSexe(sexe);

        patient.setCin(
                normalize(cin)
        );

        patient.setTelephone(
                normalize(telephone)
        );

        patient.setEmail(
                normalize(email)
        );

        patient.setAdresse(
                normalize(adresse)
        );

        patient.setProfession(
                normalize(profession)
        );

        patient.setGroupeSanguin(

                groupeSanguin == null
                        ? GroupeSanguin.INCONNU
                        : groupeSanguin
        );

        patient.setMutuelle(
                normalize(mutuelle)
        );

        patient.setNumeroAssurance(
                normalize(numeroAssurance)
        );

        patient.setContactUrgenceNom(
                normalize(contactUrgenceNom)
        );

        patient.setContactUrgenceTelephone(
                normalize(contactUrgenceTelephone)
        );
    }

    // Normalisation des chaînes de caractères

    private static String normalize(
            String value
    ) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }
}