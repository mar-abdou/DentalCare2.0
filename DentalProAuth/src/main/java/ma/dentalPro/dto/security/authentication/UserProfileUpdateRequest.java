package ma.dentalPro.dto.security.authentication;

import java.time.LocalDate;
import ma.dentalPro.domain.enums.Sexe;

/** Informations personnelles modifiables par l'utilisateur connecté. */
public record UserProfileUpdateRequest(String nom, String prenom, String email, String adresse,
                                       String cin, String telephone, Sexe sexe,
                                       LocalDate dateNaissance) { }
