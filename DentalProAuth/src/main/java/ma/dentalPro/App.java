package ma.dentalPro;

import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.view.palette.alert.Alert;


public class App 
{
    public static void main(String[] args)
    {
        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(null,
                        "DentalPro ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l’application.");
                return;
            }
            context.getBean(LoginController.class).showLoginView();
        });
    }
}
