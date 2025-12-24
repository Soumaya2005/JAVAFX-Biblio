package application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class Controller {

    @FXML private TextField si_username;
    @FXML private TextField si_email;
    @FXML private PasswordField si_password;

    @FXML private Button createbtn;
    @FXML private Button btnlogin;
    @FXML private Label messageLabel;

    // =========================
    // NAVIGATION
    // =========================

    @FXML
    private void handleLogin() {
        switchScene("/design/login.fxml");
    }

    @FXML
    private void handleCreate() {
        switchScene("/design/Create_account.fxml");
    }

    private void switchScene(String fxml) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage) si_username.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // CREATE ACCOUNT
    // =========================

    @FXML
    private void handleCreateAccount() {

        String username = text(si_username);
        String email = text(si_email);
        String password = text(si_password);

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            setMessage("❌ Tous les champs sont obligatoires");
            return;
        }

        String sql = "INSERT INTO users(username, email, password, role) VALUES (?, ?, ?, 'USER')";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setString(3, password);
            stmt.executeUpdate();

            setMessage("✅ Compte créé avec succès");

        } catch (Exception e) {
            e.printStackTrace();
            setMessage("❌ Email déjà utilisé");
        }
    }

    // =========================
    // LOGIN
    // =========================

    @FXML
    private void VerifyLogin() {

        String username = text(si_username);
        String password = text(si_password);

        if (username.isEmpty() || password.isEmpty()) {
            alert("Erreur", "Veuillez remplir tous les champs !");
            return;
        }

        String query = "SELECT id, role FROM users WHERE username=? AND password=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(query)) {

            pst.setString(1, username);
            pst.setString(2, password);

            try (ResultSet rs = pst.executeQuery()) {

                if (!rs.next()) {
                    alert("Erreur", "Nom d'utilisateur ou mot de passe incorrect !");
                    return;
                }

                int userId = rs.getInt("id");
                String role = rs.getString("role");

                Stage stage = (Stage) si_username.getScene().getWindow();

                if ("admin".equalsIgnoreCase(role)) {
                    Parent root = FXMLLoader.load(getClass().getResource("/design/dashboard.fxml"));
                    stage.setScene(new Scene(root));
                    stage.setTitle("Dashboard Admin");
                } else {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/design/userMenu.fxml"));
                    Parent root = loader.load();

                    UserMenuController controller = loader.getController();
                    controller.setCurrentUserId(userId);

                    stage.setScene(new Scene(root));
                    stage.setTitle("Catalogue Utilisateur");
                }

                stage.show();
            }

        } catch (Exception e) {
            e.printStackTrace();
            alert("Erreur", "Erreur de connexion !");
        }
    }

    // =========================
    // HELPERS
    // =========================

    private String text(TextField f) {
        return (f == null || f.getText() == null) ? "" : f.getText().trim();
    }

    private String text(PasswordField f) {
        return (f == null || f.getText() == null) ? "" : f.getText().trim();
    }

    private void setMessage(String msg) {
        if (messageLabel != null) {
            messageLabel.setText(msg);
        } else {
            alert("Info", msg);
        }
    }

    private void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}


