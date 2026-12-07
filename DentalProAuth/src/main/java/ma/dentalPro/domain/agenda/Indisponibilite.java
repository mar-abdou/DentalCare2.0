package ma.dentalPro.domain.agenda;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.users.Medecin;

/** Plage pendant laquelle un médecin ne peut pas recevoir de rendez-vous. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Indisponibilite {

    private Long idIndisponibilite;
    private Medecin medecin;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String motif;

    public boolean chevauche(LocalDateTime autreDebut, LocalDateTime autreFin) {
        return debut.isBefore(autreFin) && autreDebut.isBefore(fin);
    }
}