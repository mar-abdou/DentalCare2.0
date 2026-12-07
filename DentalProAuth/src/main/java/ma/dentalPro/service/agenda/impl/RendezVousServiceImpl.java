package ma.dentalPro.service.agenda.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.agenda.RendezVous;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.domain.users.Medecin;
import ma.dentalPro.dto.agenda.mapper.AgendaDtoMapper;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalPro.repository.api.agenda.RendezVousRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.service.agenda.api.RendezVousFormValidator;
import ma.dentalPro.service.agenda.api.RendezVousService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Règles métier des rendez-vous : créneau libre, indisponibilités, statuts. */
@AllArgsConstructor
public class RendezVousServiceImpl implements RendezVousService {

    private final RendezVousRepo rdvRepo;
    private final IndisponibiliteRepo indisponibiliteRepo;
    private final DossierMedicalRepo dossierRepo;
    private final RendezVousFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;

    @Override
    public RendezVousDto planifier(RendezVousCreateRequest request) {
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            // 1) Verrou : deux réservations pour le même médecin passent l'une après l'autre.
            verrouillerMedecin(request.idMedecin());

            var dossier = dossierRepo.findByPatientId(request.idPatient());
            if (dossier == null) throw new ServiceException("Ce patient n'a pas de dossier médical");

            // 2) Contrôles, puis 3) enregistrement : tout dans la même transaction.
            verifierCreneauLibre(request.idMedecin(), request.debut(), request.fin(), null);

            var rdv = RendezVous.builder()
                    .dossier(dossier)
                    .medecin(medecinReference(request.idMedecin()))
                    .debut(request.debut())
                    .fin(request.fin())
                    .motif(nettoyer(request.motif()))
                    .statut(StatutRdv.PLANIFIE)
                    .build();
            rdvRepo.save(rdv);
            return AgendaDtoMapper.toRendezVousDto(rdvRepo.findById(rdv.getIdRdv()));
        });
    }

    @Override
    public RendezVousDto modifier(RendezVousUpdateRequest request) {
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            verrouillerMedecin(request.idMedecin());

            var rdv = rdvRepo.findById(request.idRdv());
            if (rdv == null) throw new ServiceException("Rendez-vous introuvable");
            if (!rdv.getStatut().peutEtreModifie()) {
                throw new ServiceException("Ce rendez-vous ne peut plus être déplacé (statut : "
                        + rdv.getStatut() + ")");
            }

            // Le RDV exclut son propre créneau du contrôle de conflit.
            verifierCreneauLibre(request.idMedecin(), request.debut(), request.fin(), rdv.getIdRdv());

            rdv.setMedecin(medecinReference(request.idMedecin()));
            rdv.setDebut(request.debut());
            rdv.setFin(request.fin());
            rdv.setMotif(nettoyer(request.motif()));
            rdvRepo.update(rdv);
            return AgendaDtoMapper.toRendezVousDto(rdvRepo.findById(rdv.getIdRdv()));
        });
    }

    @Override
    public RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut) {
        requireId(idRdv, "Le rendez-vous est obligatoire");
        if (nouveauStatut == null) throw new ServiceException("Le nouveau statut est obligatoire");

        return transactionManager.execute(() -> {
            var rdv = rdvRepo.findById(idRdv);
            if (rdv == null) throw new ServiceException("Rendez-vous introuvable");
            if (!rdv.getStatut().peutPasserA(nouveauStatut)) {
                throw new ServiceException("Changement impossible : %s → %s"
                        .formatted(rdv.getStatut(), nouveauStatut));
            }
            // L'heure d'arrivée est posée quand le patient arrive, puis conservée.
            var heureArrivee = nouveauStatut == StatutRdv.ARRIVE
                    ? LocalDateTime.now() : rdv.getHeureArrivee();
            rdvRepo.updateStatut(idRdv, nouveauStatut, heureArrivee);
            return AgendaDtoMapper.toRendezVousDto(rdvRepo.findById(idRdv));
        });
    }

    @Override
    public List<RendezVousDto> consulterAgenda(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        requireId(idMedecin, "Le médecin est obligatoire");
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw new ServiceException("La période de consultation est invalide");
        }
        return rdvRepo.findByMedecinAndPeriode(idMedecin, debut, fin).stream()
                .map(AgendaDtoMapper::toRendezVousDto)
                .toList();
    }

    @Override
    public RendezVousDto findById(Long idRdv) {
        requireId(idRdv, "Le rendez-vous est obligatoire");
        var rdv = rdvRepo.findById(idRdv);
        if (rdv == null) throw new ServiceException("Rendez-vous introuvable");
        return AgendaDtoMapper.toRendezVousDto(rdv);
    }

    @Override
    public List<MedecinOptionDto> listerMedecins() {
        return rdvRepo.findMedecins().stream()
                .map(m -> new MedecinOptionDto(m.getId(),
                        ((m.getPrenom() == null ? "" : m.getPrenom()) + " "
                                + (m.getNom() == null ? "" : m.getNom())).trim()))
                .toList();
    }

    // ------------------------- méthodes privées -------------------------

    private void verrouillerMedecin(Long idMedecin) {
        if (!rdvRepo.verrouillerMedecin(idMedecin)) throw new ServiceException("Médecin introuvable");
    }

    private void verifierCreneauLibre(Long idMedecin, LocalDateTime debut, LocalDateTime fin, Long idRdvIgnore) {
        if (indisponibiliteRepo.existeChevauchement(idMedecin, debut, fin)) {
            throw new ServiceException("Le médecin est indisponible sur ce créneau.");
        }
        if (rdvRepo.existeConflit(idMedecin, debut, fin, idRdvIgnore)) {
            throw new ServiceException("Le créneau est déjà occupé pour ce médecin.");
        }
    }

    private Medecin medecinReference(Long id) {
        var medecin = new Medecin();
        medecin.setId(id);
        return medecin;
    }

    private String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }

    private void requireValid(Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }
}