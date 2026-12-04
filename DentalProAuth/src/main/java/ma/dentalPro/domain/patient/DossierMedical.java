package ma.dentalPro.domain.patient;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import ma.dentalPro.domain.users.Medecin;

/**
 * Dossier médical initial du patient. Il identifie son propriétaire, le
 * médecin qui l'a créé et ses dates de création et de mise à jour.
 * Les antécédents sont directement portés par le patient.
 */
@Getter
@Setter
public class DossierMedical {

    private Long idDossier;
    private String numeroDossier;
    private Patient patientProprietaire;
    private Medecin medecinCreateur;
    private LocalDateTime dateCreation;
    private LocalDateTime dateDerniereMiseAJour;

    public DossierMedical() {
        this(null, null);
    }

    public DossierMedical(Patient patientProprietaire, Medecin medecinCreateur) {
        this.numeroDossier = genererNumeroDossier();
        this.patientProprietaire = patientProprietaire;
        this.medecinCreateur = medecinCreateur;
        this.dateCreation = LocalDateTime.now();
        this.dateDerniereMiseAJour = this.dateCreation;
    }

    /** Met à jour la date de dernière modification du dossier. */
    public void actualiserDateModification() {
        dateDerniereMiseAJour = LocalDateTime.now();
    }

    private String genererNumeroDossier() {
        return "DM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
