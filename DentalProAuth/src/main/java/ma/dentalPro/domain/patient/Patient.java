package ma.dentalPro.domain.patient;

import java.time.LocalDate;
import java.util.*;
import lombok.Data;
import lombok.ToString;
import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;
import ma.dentalPro.domain.users.Medecin;

@Data
public class Patient implements Comparable<Patient> {

    private Long idPatient;
    private String nom;
    private String prenom;
    private Integer age;
    private LocalDate dateNaissance;
    private Sexe sexe;
    private String cin;
    private String passeport;
    private String telephone;
    private String email;
    private String adresse;
    private String profession;
    private GroupeSanguin groupeSanguin =
            GroupeSanguin.INCONNU;

    private String mutuelle;
    private String numeroAssurance;
    private String contactUrgenceNom;
    private String contactUrgenceTelephone;

    private boolean archive = false;

    private final List<Antecedent> antecedents =
            new ArrayList<>();

    @ToString.Exclude
    private DossierMedical dossierMedical;

    public Patient() {
        initialiserDossierMedical(null);
    }

    public Patient(Long idPatient, String nom, Integer age) {
        this.idPatient = idPatient;
        this.nom = nom;
        this.age = age;
        initialiserDossierMedical(null);
    }

    public Patient(
            String nom,
            String prenom,
            LocalDate dateNaissance,
            Sexe sexe,
            String telephone,
            String email,
            Medecin medecinCreateur
    ) {
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
        this.telephone = telephone;
        this.email = email;

        initialiserDossierMedical(medecinCreateur);
    }

    public final void initialiserDossierMedical(
            Medecin medecinCreateur
    ) {
        if (dossierMedical == null) {
            dossierMedical = new DossierMedical(
                    this, medecinCreateur
            );
        } else {
            dossierMedical.setPatientProprietaire(this);

            if (dossierMedical.getMedecinCreateur() == null) {
                dossierMedical.setMedecinCreateur(
                        medecinCreateur
                );
            }
        }
    }

    public String getNomComplet() {
        return (
                (prenom == null ? "" : prenom)
                        + " "
                        + (nom == null ? "" : nom)
        ).trim();
    }

    public List<Antecedent> getAntecedents() {
        return Collections.unmodifiableList(antecedents);
    }

    public void chargerAntecedents(
            Collection<Antecedent> antecedentsSelectionnes
    ) {
        antecedents.clear();

        if (antecedentsSelectionnes != null) {
            antecedentsSelectionnes.forEach(
                    this::ajouterAntecedent
            );
        }
    }

    public void ajouterAntecedent(Antecedent antecedent) {
        if (antecedent == null) {
            throw new IllegalArgumentException(
                    "L'antécédent ne peut pas être null"
            );
        }

        if (!contientAntecedent(antecedent)) {
            antecedents.add(antecedent);
        }
    }

    public boolean supprimerAntecedent(
            Antecedent antecedent
    ) {
        if (antecedent == null) {
            return false;
        }

        return antecedents.removeIf(
                existant -> memeAntecedent(
                        existant, antecedent
                )
        );
    }

    private boolean contientAntecedent(
            Antecedent antecedent
    ) {
        return antecedents.stream().anyMatch(
                existant -> memeAntecedent(
                        existant, antecedent
                )
        );
    }

    private boolean memeAntecedent(
            Antecedent premier,
            Antecedent second
    ) {
        if (premier.getIdAntecedent() != null
                && second.getIdAntecedent() != null) {

            return premier.getIdAntecedent().equals(
                    second.getIdAntecedent()
            );
        }

        return premier.getCode() != null
                && second.getCode() != null
                && premier.getCode().equalsIgnoreCase(
                second.getCode()
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof Patient patient)) {
            return false;
        }

        return idPatient != null
                && Objects.equals(
                idPatient, patient.idPatient
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPatient);
    }

    @Override
    public int compareTo(Patient autre) {
        if (autre == null) return 1;

        return getNomComplet().compareToIgnoreCase(
                autre.getNomComplet()
        );
    }
}