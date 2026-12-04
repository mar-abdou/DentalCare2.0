package ma.dentalPro.dto.patient.response;

import java.time.LocalDate;
import java.util.List;

import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;

/**
 * DTO représentant la fiche complète d'un patient.
 *
 * Contient les informations personnelles,
 * administratives et médicales autorisées.
 */
public record PatientDetailsDto(

        // Identifiant du patient
        Long id,

        // Informations personnelles
        String nom,
        String prenom,
        String nomComplet,
        Integer age,
        LocalDate dateNaissance,
        Sexe sexe,
        String cin,

        // Coordonnées
        String telephone,
        String email,
        String adresse,
        String profession,

        // Information médicale
        GroupeSanguin groupeSanguin,

        // Informations administratives
        String mutuelle,
        String numeroAssurance,

        // Contact d'urgence
        String contactUrgenceNom,
        String contactUrgenceTelephone,

        // Dossier médical
        DossierMedicalDto dossierMedical,

        // Antécédents médicaux
        List<AntecedentDto> antecedents,

        // Numéro de passeport
        String passeport,

        // Statut d'archivage
        boolean archive

) {

    /**
     * Constructeur compact.
     */
    public PatientDetailsDto {

        antecedents = antecedents == null
                ? List.of()
                : List.copyOf(antecedents);

        if (nomComplet == null || nomComplet.isBlank()) {

            nomComplet = (
                    (nom == null ? "" : nom)
                            + " "
                            + (prenom == null ? "" : prenom)
            ).trim();
        }
    }

    /**
     * Constructeur compatible avec les anciens
     * appels du mapper et des services.
     */
    public PatientDetailsDto(

            Long id,
            String nom,
            String prenom,
            String nomComplet,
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
            String contactUrgenceTelephone,
            DossierMedicalDto dossierMedical,
            List<AntecedentDto> antecedents

    ) {

        this(
                id,
                nom,
                prenom,
                nomComplet,
                age,
                dateNaissance,
                sexe,
                cin,
                telephone,
                email,
                adresse,
                profession,
                groupeSanguin,
                mutuelle,
                numeroAssurance,
                contactUrgenceNom,
                contactUrgenceTelephone,
                dossierMedical,
                antecedents,
                null,
                false
        );
    }

    /**
     * Vérifier si le patient est actif.
     */
    public boolean isActif() {

        return !archive;
    }

    /**
     * Retourner le statut administratif du patient.
     */
    public String statutAdministratif() {

        return archive
                ? "Archivé"
                : "Actif";
    }

    /**
     * Vérifier si le patient possède un document
     * d'identité renseigné.
     */
    public boolean hasDocumentIdentite() {

        return (cin != null && !cin.isBlank())
                || (passeport != null && !passeport.isBlank());
    }
}