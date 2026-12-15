package ma.dentalPro.service.security.authentication.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import ma.dentalPro.repository.api.security.PasswordRecoveryRepo;
import ma.dentalPro.repository.api.security.PasswordRecoveryRepo.LockedAccount;
import ma.dentalPro.repository.api.security.PasswordRecoveryRepo.Challenge;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.security.authentication.api.RecoveryMailer;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.shared.consoleLog.ConsoleLogger;

public final class PasswordRecoveryService {
    private static final int LIFETIME_SECONDS = 600;
    private static final int MAX_ATTEMPTS = 5;
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String INVALID = "Code incorrect, expiré ou déjà utilisé.";
    private final SecureRandom random = new SecureRandom();
    private final PasswordRecoveryRepo repository;
    private final PasswordEncoder passwords;
    private final RecoveryMailer mailer;
    private final Executor delivery;
    private final String dummyHash;

    public PasswordRecoveryService(PasswordRecoveryRepo repository, PasswordEncoder passwords,
                                   RecoveryMailer mailer, Executor delivery) {
        this.repository = repository;
        this.passwords = passwords;
        this.mailer = mailer;
        this.delivery = delivery;
        this.dummyHash = passwords.encode(newCode());
    }

    public void request(String email) {
        String address = address(email);
        if (mailer == null) throw new ServiceException("La récupération par e-mail est indisponible.");
        try {
            delivery.execute(() -> issueAndSend(address));
        } catch (RejectedExecutionException ex) {
            throw new ServiceException("Service momentanément occupé. Réessayez plus tard.");
        }
    }

    private void issueAndSend(String address) {
        try {
            String code = newCode();
            String recipient = repository.withLockedAccount(address, account -> {
                if (account == null) return null;
                var previous = account.challenge();
                if (previous != null && previous.expiresAt() > account.now()) return null;
                account.issue(previous != null, binding(account), passwords.encode(code),
                        account.now() + LIFETIME_SECONDS, MAX_ATTEMPTS);
                return account.email();
            });
            if (recipient != null) mailer.sendCode(recipient, code);
        } catch (Exception ex) {
            // SMTP errors can contain addresses or message content. Never log their payload.
            ConsoleLogger.warn("Impossible de traiter un envoi de récupération.");
        }
    }

    public String verify(String email, String suppliedCode) {
        String code = suppliedCode == null || suppliedCode.length() > 64
                ? "" : suppliedCode.strip().toUpperCase(Locale.ROOT);
        String grant = repository.withLockedAccount(address(email), account -> {
            var challenge = account == null ? null : account.challenge();
            boolean usable = valid(account, challenge) && challenge.codeHash() != null && challenge.attemptsLeft() > 0;
            boolean matches = passwords.matches(code.length() == 12 ? code : "",
                    usable ? challenge.codeHash() : dummyHash);
            if (!usable) return null;
            if (!matches) {
                account.failedAttempt();
                return null; // Commit the failed attempt before reporting it to the caller.
            }
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            account.replaceCodeWithGrant(digest(token));
            return token;
        });
        if (grant == null) throw new ServiceException(INVALID);
        return grant;
    }

    public void reset(String email, String grant, String password, String confirmation) {
        repository.withLockedAccount(address(email), account -> {
            var challenge = account == null ? null : account.challenge();
            if (!valid(account, challenge) || challenge.grantHash() == null || grant == null
                    || grant.length() != 43 || !MessageDigest.isEqual(challenge.grantHash(), digest(grant))) {
                throw new ServiceException("Autorisation expirée ou invalide. Recommencez la récupération.");
            }
            var error = PasswordPolicy.validateNewPassword(account.login(), password);
            if (error != null) throw new ServiceException(error);
            if (!password.equals(confirmation)) throw new ServiceException("La confirmation est différente.");
            if (passwords.matches(password, account.passwordHash())) {
                throw new ServiceException("Choisissez un mot de passe différent de l'ancien.");
            }
            if (!account.replacePassword(passwords.encode(password))) {
                throw new ServiceException("Réinitialisation impossible. Recommencez la récupération.");
            }
            account.replaceCodeWithGrant(null);
            return null;
        });
    }

    private String newCode() {
        var code = new StringBuilder(12);
        for (int i = 0; i < 12; i++) code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return code.toString();
    }

    private static boolean valid(LockedAccount account, Challenge challenge) {
        return challenge != null && challenge.expiresAt() > account.now()
                && MessageDigest.isEqual(challenge.binding(), binding(account));
    }

    private static byte[] binding(LockedAccount account) {
        return digest(account.email() + "\n" + account.passwordHash());
    }

    private static byte[] digest(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String address(String input) {
        String value = input == null ? "" : input.strip();
        if (value.length() > 190 || value.chars().anyMatch(Character::isISOControl)
                || !value.matches("^[^@\\s<>,;]+@[^@\\s<>,;]+\\.[^@\\s<>,;]+$")) {
            throw new ServiceException("Saisissez une adresse e-mail valide.");
        }
        return value;
    }
}
