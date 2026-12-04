package ma.dentalPro.dto.patient.request;

import java.time.LocalDate;
import java.util.List;

import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;

/**
 * DTO contenant les informations modifiables
 * de la fiche d'un patient existant.
 */
public record PatientUpdateRequest(

        // Identifiant du patient
        Long idPatient,

        // Informations personnelles
        String nom,
        String prenom,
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

        // Antécédents médicaux
        List<Long> antecedentIds,

        // Numéro de passeport
        String passeport

) {

    /**
     * Constructeur compact.
     */
    public PatientUpdateRequest {

        antecedentIds = antecedentIds == null
                ? List.of()
                : List.copyOf(antecedentIds);

        cin = normalize(cin);

        passeport = normalize(passeport);
    }

    /**
     * Constructeur compatible avec les anciens
     * appels du formulaire de modification.
     */
    public PatientUpdateRequest(

            Long idPatient,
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
            String contactUrgenceTelephone,
            List<Long> antecedentIds

    ) {

        this(
                idPatient,
                nom,
                prenom,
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
                antecedentIds,
                null
        );
    }

    /**
     * Normaliser les valeurs facultatives.
     */
    private static String normalize(String value) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }
}