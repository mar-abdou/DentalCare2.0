package ma.dentalPro.domain.users;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.RoleType;

@Data  @NoArgsConstructor  @AllArgsConstructor
public class Role {

    private Long              id;
    private String          libelle;
    private RoleType type;
    private List<String>    privileges = new ArrayList<>();

    @Override
    public String toString() {
                            return """
                                       ————————————————————————————   
                                       Role %s
                                       - Privilèges : %s
                                       ————————————————————————————
                                    """.formatted(type , privileges);
    }
}
