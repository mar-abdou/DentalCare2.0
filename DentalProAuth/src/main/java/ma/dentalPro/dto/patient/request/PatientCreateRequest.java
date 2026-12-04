package ma.dentalPro.dto.patient.request;

import java.time.LocalDate;
import java.util.List;

import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;

/**
 * DTO contenant les informations nécessaires
 * à la création d'un nouveau patient.
 */
public record PatientCreateRequest(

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

        // Médecin responsable
        Long medecinCreateurId,

        // Antécédents médicaux
        List<Long> antecedentIds,

        // Passeport
        String passeport

) {

    /**
     * Constructeur compact.
     */
    public PatientCreateRequest {

        antecedentIds = antecedentIds == null
                ? List.of()
                : List.copyOf(antecedentIds);

        cin = normalize(cin);

        passeport = normalize(passeport);
    }

    /**
     * Constructeur compatible avec les anciens
     * appels du formulaire patient.
     */
    public PatientCreateRequest(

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
            Long medecinCreateurId,
            List<Long> antecedentIds

    ) {

        this(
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
                medecinCreateurId,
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