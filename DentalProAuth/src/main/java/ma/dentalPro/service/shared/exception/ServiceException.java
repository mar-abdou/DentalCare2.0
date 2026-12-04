package ma.dentalPro.service.shared.exception;

/**
 * Exception métier commune à la couche service.
 * Elle masque les détails techniques des couches inférieures et permet aux
 * contrôleurs d'identifier clairement un échec d'un cas d'utilisation.
 */
public class ServiceException extends RuntimeException {

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
