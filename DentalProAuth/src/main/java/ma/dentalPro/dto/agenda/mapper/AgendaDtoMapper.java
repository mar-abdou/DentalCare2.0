
package ma.dentalPro.dto.agenda.mapper;

import ma.dentalPro.domain.agenda.Indisponibilite;
import ma.dentalPro.domain.agenda.RendezVous;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;

/** Convertit les entités du module agenda en DTO. */
public final class AgendaDtoMapper {

    private AgendaDtoMapper() { }

    public static RendezVousDto toRendezVousDto(RendezVous rdv) {
        var dossier = rdv.getDossier();
        var patient = dossier == null ? null : dossier.getPatientProprietaire();
        var medecin = rdv.getMedecin();
        return new RendezVousDto(
                rdv.getIdRdv(),
                patient == null ? null : patient.getIdPatient(),
                patient == null ? null : nomComplet(patient.getPrenom(), patient.getNom()),
                patient == null ? null : patient.getTelephone(),
                dossier == null ? null : dossier.getNumeroDossier(),
                medecin == null ? null : medecin.getId(),
                medecin == null ? null : nomComplet(medecin.getPrenom(), medecin.getNom()),
                rdv.getDebut(),
                rdv.getFin(),
                rdv.getMotif(),
                rdv.getStatut(),
                rdv.getHeureArrivee());
    }

    public static IndisponibiliteDto toIndisponibiliteDto(Indisponibilite indisponibilite) {
        var medecin = indisponibilite.getMedecin();
        return new IndisponibiliteDto(
                indisponibilite.getIdIndisponibilite(),
                medecin == null ? null : medecin.getId(),
                medecin == null ? null : nomComplet(medecin.getPrenom(), medecin.getNom()),
                indisponibilite.getDebut(),
                indisponibilite.getFin(),
                indisponibilite.getMotif());
    }

    public static FileAttenteDto toFileAttenteDto(RendezVous rdv, int position) {
        var patient = rdv.getDossier() == null ? null : rdv.getDossier().getPatientProprietaire();
        return new FileAttenteDto(
                position,
                rdv.getIdRdv(),
                patient == null ? null : nomComplet(patient.getPrenom(), patient.getNom()),
                rdv.getHeureArrivee(),
                rdv.getDebut(),
                rdv.getMotif());
    }

    private static String nomComplet(String prenom, String nom) {
        var p = prenom == null ? "" : prenom.trim();
        var n = nom == null ? "" : nom.trim();
        return (p + " " + n).trim();
    }
}

