package ma.dentalPro.service.security.authentication.mail;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import ma.dentalPro.service.security.authentication.api.RecoveryMailer;

/** Authenticated SMTP submission using mandatory STARTTLS and certificate validation. */
public final class SmtpRecoveryMailer implements RecoveryMailer {
    private static final Logger SMTP_WIRE_LOG = Logger.getLogger("org.eclipse.angus.mail.smtp.protocol");
    private final Session session;
    private final String user;
    private final String password;
    private final String from;

    public static RecoveryMailer fromConfiguration(Properties config) {
        String host = config.getProperty("recovery.smtp.host", "").strip();
        String from = config.getProperty("recovery.smtp.from", "").strip();
        String user = config.getProperty("recovery.smtp.user", "").strip();
        String password = System.getenv("DENTALPRO_SMTP_PASSWORD");
        if (host.isEmpty() || from.isEmpty() || user.isEmpty() || password == null || password.isBlank()) return null;
        Properties mail = new Properties();
        mail.setProperty("mail.smtp.host", host);
        mail.setProperty("mail.smtp.port", config.getProperty("recovery.smtp.port", "587").strip());
        mail.setProperty("mail.smtp.auth", "true");
        mail.setProperty("mail.smtp.starttls.enable", "true");
        mail.setProperty("mail.smtp.starttls.required", "true");
        mail.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        mail.setProperty("mail.smtp.connectiontimeout", "5000");
        mail.setProperty("mail.smtp.timeout", "10000");
        mail.setProperty("mail.smtp.writetimeout", "10000");
        return new SmtpRecoveryMailer(Session.getInstance(mail), user, password, from);
    }

    private SmtpRecoveryMailer(Session session, String user, String password, String from) {
        // Protocol tracing includes message bodies when an operator enables verbose root logging.
        SMTP_WIRE_LOG.setLevel(Level.OFF);
        this.session = session;
        this.user = user;
        this.password = password;
        this.from = from;
    }

    @Override public void sendCode(String registeredEmail, String code) throws Exception {
        var message = new MimeMessage(session);
        message.setFrom(mailbox(from));
        message.setRecipient(Message.RecipientType.TO, mailbox(registeredEmail));
        message.setSubject("DentalPro — Récupération du mot de passe", "UTF-8");
        message.setText("Votre code DentalPro : " + code
                + "\nCe code est valable 10 minutes. Si vous n’avez rien demandé, ignorez ce message.", "UTF-8");
        message.saveChanges();
        try (var transport = session.getTransport("smtp")) {
            transport.connect(user, password);
            transport.sendMessage(message, message.getAllRecipients());
        }
    }

    private static InternetAddress mailbox(String value) throws jakarta.mail.internet.AddressException {
        var address = new InternetAddress(value, true);
        address.validate();
        if (address.isGroup() || !value.equals(address.getAddress()) || value.chars().anyMatch(Character::isISOControl)) {
            throw new jakarta.mail.internet.AddressException("Adresse de messagerie invalide");
        }
        return address;
    }
}
