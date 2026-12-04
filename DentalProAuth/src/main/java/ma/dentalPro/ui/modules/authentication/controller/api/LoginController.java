package ma.dentalPro.ui.modules.authentication.controller.api;


import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface LoginController {

    void showLoginView();

    // callbacks venant de la vue
    void onLoginRequested(String login, String password);
    void onCancelRequested();

    void onLoginSuccess(UserPrincipal principal);
}
