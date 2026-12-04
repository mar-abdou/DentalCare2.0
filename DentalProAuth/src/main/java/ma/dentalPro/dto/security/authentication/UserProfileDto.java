package ma.dentalPro.dto.security.authentication;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.Sexe;

/** Profil complet affichable de l'utilisateur connecté, sans mot de passe. */
public record UserProfileDto(Long id, String nom, String prenom, String email, String adresse,
                             String cin, String telephone, Sexe sexe, String login,
                             LocalDate dateNaissance, String avatar, RoleType role,
                             LocalDateTime derniereConnexion,
                             LocalDateTime debutSession,
                             List<String> privileges,
                             Map<String, String> informationsProfessionnelles) { }
