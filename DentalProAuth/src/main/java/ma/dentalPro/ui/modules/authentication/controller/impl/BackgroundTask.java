package ma.dentalPro.ui.modules.authentication.controller.impl;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;

/** JDBC et BCrypt en arrière-plan, retours exclusivement sur le thread Swing. */
public final class BackgroundTask {
    private BackgroundTask() {}

    public static <T> void run(Supplier<T> work, Consumer<T> success, Consumer<Throwable> failure) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return work.get(); }

            @Override protected void done() {
                try {
                    success.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    failure.accept(ex);
                } catch (ExecutionException ex) {
                    failure.accept(ex.getCause());
                }
            }
        }.execute();
    }
}
