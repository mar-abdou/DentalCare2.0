package ma.dentalPro.service.security.authorization;

import ma.dentalPro.service.shared.exception.ServiceException;

public final class AccessDeniedException extends ServiceException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
