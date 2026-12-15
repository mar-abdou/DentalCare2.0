package ma.dentalPro.repository.api.security;

import java.util.function.Function;

/** A recovery operation locks one account and commits its changes atomically. */
public interface PasswordRecoveryRepo {
    <T> T withLockedAccount(String email, Function<LockedAccount, T> operation);

    record Challenge(byte[] binding, String codeHash, byte[] grantHash, long expiresAt, int attemptsLeft) {}

    interface LockedAccount {
        String email();
        String login();
        String passwordHash();
        long now();
        Challenge challenge();
        void issue(boolean existing, byte[] binding, String hash, long expiry, int attempts);
        void failedAttempt();
        void replaceCodeWithGrant(byte[] grantHash);
        boolean replacePassword(String hash);
    }
}
