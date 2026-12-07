package ma.dentalPro.service.agenda.impl;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.agenda.Indisponibilite;
import ma.dentalPro.domain.users.Medecin;
import ma.dentalPro.dto.agenda.mapper.AgendaDtoMapper;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;
import ma.dentalPro.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalPro.repository.api.agenda.RendezVousRepo;
import ma.dentalPro.service.agenda.api.IndisponibiliteService;
import ma.dentalPro.service.agenda.api.RendezVousFormValidator;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Règles métier des indisponibilités : bloquer un créneau et signaler les RDV à déplacer. */
@AllArgsConstructor
public class IndisponibiliteServiceImpl implements IndisponibiliteService {

    private final IndisponibiliteRepo indisponibiliteRepo;
    private final RendezVousRepo rdvRepo;
    private final RendezVousFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;

    @Override
    public IndisponibiliteResultDto declarer(IndisponibiliteCreateRequest request) {
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            // Même verrou que la planification : pas de RDV créé pendant la déclaration.
            if (!rdvRepo.verrouillerMedecin(request.idMedecin())) {
                throw new ServiceException("Médecin introuvable");
            }

            var medecin = new Medecin();
            medecin.setId(request.idMedecin());
            var indisponibilite = Indisponibilite.builder()
                    .medecin(medecin)
                    .debut(request.debut())
                    .fin(request.fin())
                    .motif(request.motif() == null || request.motif().isBlank() ? null : request.motif().trim())
                    .build();
            indisponibiliteRepo.save(indisponibilite);

            // Les RDV déjà pris sur cette plage ne sont pas annulés : on les signale (CA-16).
            var rdvAReplanifier = rdvRepo
                    .findActifsChevauchant(request.idMedecin(), request.debut(), request.fin())
                    .stream()
                    .map(AgendaDtoMapper::toRendezVousDto)
                    .toList();

            var enregistree = indisponibiliteRepo.findById(indisponibilite.getIdIndisponibilite());
            return new IndisponibiliteResultDto(
                    AgendaDtoMapper.toIndisponibiliteDto(enregistree), rdvAReplanifier);
        });
    }

    @Override
    public List<IndisponibiliteDto> lister(Long idMedecin) {
        if (idMedecin == null || idMedecin <= 0) throw new ServiceException("Le médecin est obligatoire");
        return indisponibiliteRepo.findByMedecin(idMedecin).stream()
                .map(AgendaDtoMapper::toIndisponibiliteDto)
                .toList();
    }

    @Override
    public boolean supprimer(Long idIndisponibilite) {
        if (idIndisponibilite == null || idIndisponibilite <= 0) {
            throw new ServiceException("L'indisponibilité est obligatoire");
        }
        return indisponibiliteRepo.deleteById(idIndisponibilite);
    }

    private void requireValid(Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }
}