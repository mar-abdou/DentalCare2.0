package ma.dentalPro.repository.jdbc;
import ma.dentalPro.domain.agenda.Indisponibilite;
import ma.dentalPro.domain.agenda.RendezVous;

import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalPro.domain.enums.*;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.domain.users.*;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet métier.
 * Les futurs mappings Consultation, RendezVous et autres entités seront ajoutés ici.
 */
public final class RowMappers {

    private RowMappers() {
    }

    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        var patient = new Patient();
        patient.setIdPatient(resultSet.getLong("id_patient"));
        patient.setNom(resultSet.getString("nom"));
        patient.setPrenom(resultSet.getString("prenom"));

        var age = resultSet.getObject("age", Integer.class);
        patient.setAge(age);
        var naissance = resultSet.getDate("date_naissance");
        patient.setDateNaissance(naissance == null ? null : naissance.toLocalDate());

        var sexe = resultSet.getString("sexe");
        patient.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
        patient.setCin(resultSet.getString("cin"));
        patient.setTelephone(resultSet.getString("telephone"));
        patient.setEmail(resultSet.getString("email"));
        patient.setAdresse(resultSet.getString("adresse"));
        patient.setProfession(resultSet.getString("profession"));

        var groupeSanguin = resultSet.getString("groupe_sanguin");
        patient.setGroupeSanguin(groupeSanguin == null
                ? GroupeSanguin.INCONNU
                : GroupeSanguin.valueOf(groupeSanguin));
        patient.setMutuelle(resultSet.getString("mutuelle"));
        patient.setNumeroAssurance(resultSet.getString("numero_assurance"));
        patient.setContactUrgenceNom(resultSet.getString("contact_urgence_nom"));
        patient.setContactUrgenceTelephone(resultSet.getString("contact_urgence_telephone"));
        return patient;
    }

    public static Antecedent toAntecedent(ResultSet resultSet) throws SQLException {
        return Antecedent.builder()
                .idAntecedent(resultSet.getLong("id_antecedent"))
                .code(resultSet.getString("code"))
                .type(TypeAntecedent.valueOf(resultSet.getString("type")))
                .libelle(resultSet.getString("libelle"))
                .description(resultSet.getString("description"))
                .priorite(PrioriteAntecedent.valueOf(resultSet.getString("priorite")))
                .actif(resultSet.getBoolean("actif"))
                .build();
    }

    public static DossierMedical toDossierMedical(
            ResultSet resultSet,
            Patient patient
    ) throws SQLException {
        var medecin = new Medecin();
        var medecinId = resultSet.getObject("id_medecin_createur", Long.class);
        medecin.setId(medecinId);

        var dossier = new DossierMedical();
        dossier.setIdDossier(resultSet.getLong("id_dossier"));
        dossier.setNumeroDossier(resultSet.getString("numero_dossier"));
        dossier.setPatientProprietaire(patient);
        dossier.setMedecinCreateur(medecinId == null ? null : medecin);
        dossier.setDateCreation(resultSet.getTimestamp("date_creation").toLocalDateTime());
        dossier.setDateDerniereMiseAJour(
                resultSet.getTimestamp("date_derniere_mise_a_jour").toLocalDateTime());
        return dossier;
    }

    public static Role toRole(ResultSet resultSet) throws SQLException {
        return new Role(
                resultSet.getLong("id_role"),
                resultSet.getString("libelle"),
                RoleType.valueOf(resultSet.getString("type")),
                new java.util.ArrayList<>()
        );
    }

    public static Utilisateur toUtilisateur(ResultSet resultSet) throws SQLException {
        var kind = resultSet.getString("user_kind");
        Utilisateur utilisateur = switch (kind == null ? "UTILISATEUR" : kind) {
            case "MEDECIN" -> new Medecin();
            case "SECRETAIRE" -> new Secretaire();
            case "ADMIN" -> new Admin();
            default -> new Utilisateur();
        };
        utilisateur.setId(resultSet.getLong("id_utilisateur"));
        utilisateur.setNom(resultSet.getString("nom"));
        utilisateur.setPrenom(resultSet.getString("prenom"));
        utilisateur.setEmail(resultSet.getString("email"));
        utilisateur.setAdresse(resultSet.getString("adresse"));
        utilisateur.setCin(resultSet.getString("cin"));
        utilisateur.setTel(resultSet.getString("tel"));

        var sexe = resultSet.getString("sexe");
        utilisateur.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
        utilisateur.setLogin(resultSet.getString("login"));
        utilisateur.setMotDePasse(resultSet.getString("mot_de_passe"));

        var lastLogin = resultSet.getTimestamp("last_login_date");
        utilisateur.setLastLoginDate(lastLogin == null ? null : lastLogin.toLocalDateTime());
        var naissance = resultSet.getDate("date_naissance");
        utilisateur.setDateNaissance(naissance == null ? null : naissance.toLocalDate());
        utilisateur.setAvatar(resultSet.getString("avatar"));
        if (utilisateur instanceof Staff staff) {
            staff.setSalaire(resultSet.getObject("salaire", Double.class));
            staff.setPrime(resultSet.getObject("prime", Double.class));
            var recrutement = resultSet.getDate("date_recrutement");
            staff.setDateRecrutement(recrutement == null ? null : recrutement.toLocalDate());
            staff.setSoldeConge(resultSet.getObject("solde_conge", Integer.class));
            staff.setMatricule(resultSet.getString("matricule"));
            staff.setFonction(resultSet.getString("fonction"));
            staff.setActif(resultSet.getObject("staff_actif", Boolean.class));
        }
        if (utilisateur instanceof Medecin medecin) {
            medecin.setSpecialite(resultSet.getString("specialite"));
            medecin.setNumeroOrdre(resultSet.getString("numero_ordre"));
            medecin.setGrade(resultSet.getString("grade_medecin"));
        } else if (utilisateur instanceof Secretaire secretaire) {
            secretaire.setPoste(resultSet.getString("poste_secretaire"));
            secretaire.setNiveauEtude(resultSet.getString("niveau_etude"));
            secretaire.setLangues(resultSet.getString("langues"));
        } else if (utilisateur instanceof Admin admin) {
            admin.setNiveauAcces(resultSet.getString("niveau_acces"));
            admin.setPerimetreAdministration(resultSet.getString("perimetre_administration"));
            var nomination = resultSet.getDate("date_nomination");
            admin.setDateNomination(nomination == null ? null : nomination.toLocalDate());
        }
        return utilisateur;
    }
    // ===================== MODULE AGENDA (Laila) =====================

    public static RendezVous toRendezVous(ResultSet resultSet) throws SQLException {
        var patient = new Patient();
        patient.setIdPatient(resultSet.getLong("id_patient"));
        patient.setNom(resultSet.getString("patient_nom"));
        patient.setPrenom(resultSet.getString("patient_prenom"));
        patient.setTelephone(resultSet.getString("patient_telephone"));

        var dossier = new DossierMedical();
        dossier.setIdDossier(resultSet.getLong("id_dossier"));
        dossier.setNumeroDossier(resultSet.getString("numero_dossier"));
        dossier.setPatientProprietaire(patient);

        var medecin = new Medecin();
        medecin.setId(resultSet.getLong("id_medecin"));
        medecin.setNom(resultSet.getString("medecin_nom"));
        medecin.setPrenom(resultSet.getString("medecin_prenom"));

        var arrivee = resultSet.getTimestamp("heure_arrivee");
        return RendezVous.builder()
                .idRdv(resultSet.getLong("id_rdv"))
                .dossier(dossier)
                .medecin(medecin)
                .debut(resultSet.getTimestamp("debut").toLocalDateTime())
                .fin(resultSet.getTimestamp("fin").toLocalDateTime())
                .motif(resultSet.getString("motif"))
                .statut(StatutRdv.valueOf(resultSet.getString("statut")))
                .heureArrivee(arrivee == null ? null : arrivee.toLocalDateTime())
                .build();
    }

    public static Indisponibilite toIndisponibilite(ResultSet resultSet) throws SQLException {
        var medecin = new Medecin();
        medecin.setId(resultSet.getLong("id_medecin"));
        medecin.setNom(resultSet.getString("medecin_nom"));
        medecin.setPrenom(resultSet.getString("medecin_prenom"));

        return Indisponibilite.builder()
                .idIndisponibilite(resultSet.getLong("id_indisponibilite"))
                .medecin(medecin)
                .debut(resultSet.getTimestamp("debut").toLocalDateTime())
                .fin(resultSet.getTimestamp("fin").toLocalDateTime())
                .motif(resultSet.getString("motif"))
                .build();
    }
}
