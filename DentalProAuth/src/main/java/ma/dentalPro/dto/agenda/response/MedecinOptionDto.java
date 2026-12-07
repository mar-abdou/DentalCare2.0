package ma.dentalPro.dto.agenda.response;

/** Médecin proposé dans une liste déroulante. */
public record MedecinOptionDto(Long id, String nomComplet) {

    @Override
    public String toString() {
        return nomComplet;
    }
}