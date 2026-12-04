package ma.dentalPro.dto.security.authentication;


public record AuthRequest(
        String login,
        String password) {}
