package ma.dentalPro.service.shared.transaction;

/** Bloc de travail exécuté dans une transaction JDBC. */
@FunctionalInterface
public interface TransactionCallback<T> {

    T execute() throws Exception;
}
