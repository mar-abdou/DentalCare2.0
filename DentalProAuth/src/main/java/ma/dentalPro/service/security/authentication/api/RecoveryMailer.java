package ma.dentalPro.service.security.authentication.api;

@FunctionalInterface
public interface RecoveryMailer {
    void sendCode(String registeredEmail, String code) throws Exception;
}
