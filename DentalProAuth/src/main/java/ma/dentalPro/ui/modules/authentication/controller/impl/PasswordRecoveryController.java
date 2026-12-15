package ma.dentalPro.ui.modules.authentication.controller.impl;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;
import ma.dentalPro.service.security.authentication.impl.PasswordRecoveryService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.ui.modules.authentication.view.PasswordRecoveryDialog;
import ma.dentalPro.ui.modules.authentication.view.PasswordRecoveryDialog.Step;
import ma.dentalPro.ui.view.palette.alert.Alert;

final class PasswordRecoveryController {
    private final PasswordRecoveryService service;
    private final PasswordRecoveryDialog view;
    private String email;
    private String grant;

    PasswordRecoveryController(PasswordRecoveryService service, PasswordRecoveryDialog view) {
        this.service = service;
        this.view = view;
    }

    void open() {
        view.onContinue(this::submit);
        try {
            view.setVisible(true);
        } finally {
            grant = null;
        }
    }

    private void submit() {
        switch (view.step()) {
            case EMAIL -> {
                email = view.email();
                run(() -> { service.request(email); return null; }, ignored -> view.showStep(Step.CODE));
            }
            case CODE -> {
                String code = view.code();
                run(() -> service.verify(email, code), ticket -> {
                    grant = ticket;
                    view.showStep(Step.PASSWORD);
                });
            }
            case PASSWORD -> {
                String password = view.password();
                String confirmation = view.confirmation();
                run(() -> { service.reset(email, grant, password, confirmation); return null; }, ignored -> {
                    view.dispose();
                    Alert.success(view.getOwner(), "Mot de passe réinitialisé. Vous pouvez vous connecter.");
                });
            }
        }
    }

    private <T> void run(Supplier<T> task, Consumer<T> onSuccess) {
        view.busy(true);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return task.get(); }
            @Override protected void done() {
                if (!view.isDisplayable()) return;
                view.busy(false);
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    view.error("Opération interrompue.");
                } catch (ExecutionException ex) {
                    view.error(ex.getCause() instanceof ServiceException problem ? problem.getMessage()
                            : "Service temporairement indisponible. Réessayez plus tard.");
                }
            }
        }.execute();
    }
}
