package ma.dentalPro.dto.security.authentication;


import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.Sexe;

// Représentation “sécurisée” de l’utilisateur authentifié côté service et UI (pas de mot de passe).
 public record UserPrincipal(
         Long id,
         String nom,
         String email,
         String login,
         RoleType role,
         Sexe sexe,
         List<String> privileges,
         LocalDateTime previousLoginAt,
         LocalDateTime sessionStartedAt
 ) {
 }
