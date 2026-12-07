package ma.dentalPro.service.agenda.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.mapper.AgendaDtoMapper;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.repository.api.agenda.RendezVousRepo;
import ma.dentalPro.service.agenda.api.FileAttenteService;
import ma.dentalPro.service.agenda.api.RendezVousService;
import ma.dentalPro.service.shared.exception.ServiceException;

/** File d'attente : les patients ARRIVE du jour, dans l'ordre d'arrivée. */
@AllArgsConstructor
public class FileAttenteServiceImpl implements FileAttenteService {

    private final RendezVousRepo rdvRepo;
    private final RendezVousService rendezVousService;

    @Override
    public RendezVousDto enregistrerArrivee(Long idRdv) {
        return rendezVousService.changerStatut(idRdv, StatutRdv.ARRIVE);
    }

    @Override
    public RendezVousDto demarrerConsultation(Long idRdv) {
        return rendezVousService.changerStatut(idRdv, StatutRdv.EN_COURS);
    }

    @Override
    public List<FileAttenteDto> consulterFile(Long idMedecin, LocalDate jour) {
        if (idMedecin == null || idMedecin <= 0) throw new ServiceException("Le médecin est obligatoire");
        var date = jour == null ? LocalDate.now() : jour;

        var file = new ArrayList<FileAttenteDto>();
        var position = 1;
        // Le repository ne retourne que les RDV ARRIVE, triés par heure d'arrivée :
        // un RDV passé à EN_COURS sort donc automatiquement de la file (CA-19).
        for (var rdv : rdvRepo.findFileAttente(idMedecin, date)) {
            file.add(AgendaDtoMapper.toFileAttenteDto(rdv, position++));
        }
        return file;
    }
}