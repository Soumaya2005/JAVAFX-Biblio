package application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class DashboardController {

    @FXML private StackPane contentPane;
    @FXML private TextField searchField;

    @FXML private Label booksCountLabel;
    @FXML private Label usersCountLabel;
    @FXML private Label borrowCountLabel;
    @FXML private Label lateCountLabel;

    @FXML
    public void initialize() {
        if (searchField != null) {
            searchField.setOnAction(e -> onSearch(new ActionEvent()));
        }
        loadStatsFromDB();
    }

    // ================= STATS REELLES =================
    private void loadStatsFromDB() {
        try (Connection conn = DBConnection.getConnection()) {

            setSafe(booksCountLabel, String.valueOf(count(conn, "SELECT COUNT(*) FROM books")));
            setSafe(usersCountLabel, String.valueOf(count(conn, "SELECT COUNT(*) FROM users")));

            setSafe(borrowCountLabel, String.valueOf(
                    count(conn, "SELECT COUNT(*) FROM borrowings WHERE return_date IS NULL")
            ));

            setSafe(lateCountLabel, String.valueOf(
                    count(conn,
                            "SELECT COUNT(*) FROM borrowings " +
                            "WHERE return_date IS NULL " +
                            "AND borrow_date < DATE_SUB(CURDATE(), INTERVAL 14 DAY)")
            ));

        } catch (Exception e) {
            e.printStackTrace();
            setSafe(booksCountLabel, "—");
            setSafe(usersCountLabel, "—");
            setSafe(borrowCountLabel, "—");
            setSafe(lateCountLabel, "—");
        }
    }

    private int count(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0; // ✅ rs.next() obligatoire
        }
    }

    private void setSafe(Label label, String value) {
        if (label != null) label.setText(value);
    }

    // ================= SEARCH =================
    @FXML
    public void onSearch(ActionEvent event) {
        String q = (searchField == null || searchField.getText() == null) ? "" : searchField.getText().trim();

        if (q.isEmpty()) {
            showMessage("Tape un mot-clé pour lancer la recherche 🔎");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {

            VBox box = new VBox(12);
            box.setPadding(new Insets(15));
            box.getChildren().add(title("Résultats pour : " + q));

            int total = 0;
            total += searchBooks(conn, q, box);
            total += searchUsers(conn, q, box);
            total += searchBorrowings(conn, q, box);

            if (total == 0) {
                box.getChildren().add(info("Aucun résultat trouvé."));
            }

            contentPane.getChildren().setAll(box);

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Erreur lors de la recherche.");
        }
    }

    // ---------- BOOKS ----------
    private int searchBooks(Connection conn, String q, VBox box) throws Exception {
        String sql =
                "SELECT id, title, author, year, category " +
                "FROM books " +
                "WHERE CAST(id AS CHAR)=? OR title LIKE ? OR author LIKE ? OR category LIKE ? " +
                "LIMIT 10";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, "%" + q + "%");
            ps.setString(3, "%" + q + "%");
            ps.setString(4, "%" + q + "%");

            try (ResultSet rs = ps.executeQuery()) {
                VBox section = section("📚 Livres");
                int c = 0;

                while (rs.next()) { // ✅
                    c++;
                    section.getChildren().add(row(
                            "#" + rs.getInt("id") + " | " +
                            rs.getString("title") + " — " +
                            rs.getString("author") + " | " +
                            rs.getString("category") + " | " +
                            rs.getString("year")
                    ));
                }

                if (c > 0) box.getChildren().add(section);
                return c;
            }
        }
    }

    // ---------- USERS ----------
    private int searchUsers(Connection conn, String q, VBox box) throws Exception {
        String sql =
                "SELECT id, username, email, role " +
                "FROM users " +
                "WHERE CAST(id AS CHAR)=? OR username LIKE ? OR email LIKE ? OR role LIKE ? " +
                "LIMIT 10";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, "%" + q + "%");
            ps.setString(3, "%" + q + "%");
            ps.setString(4, "%" + q + "%");

            try (ResultSet rs = ps.executeQuery()) {
                VBox section = section("👤 Utilisateurs");
                int c = 0;

                while (rs.next()) { // ✅
                    c++;
                    section.getChildren().add(row(
                            "#" + rs.getInt("id") + " | " +
                            rs.getString("username") + " — " +
                            rs.getString("email") + " (" +
                            rs.getString("role") + ")"
                    ));
                }

                if (c > 0) box.getChildren().add(section);
                return c;
            }
        }
    }

    // ---------- BORROWINGS ----------
    private int searchBorrowings(Connection conn, String q, VBox box) throws Exception {
        String sql =
                "SELECT b.id, u.username, bk.title, b.borrow_date, b.return_date " +
                "FROM borrowings b " +
                "JOIN users u ON u.id = b.user_id " +
                "JOIN books bk ON bk.id = b.book_id " +
                "WHERE CAST(b.id AS CHAR)=? OR u.username LIKE ? OR bk.title LIKE ? " +
                "LIMIT 10";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, "%" + q + "%");
            ps.setString(3, "%" + q + "%");

            try (ResultSet rs = ps.executeQuery()) {
                VBox section = section("📄 Emprunts");
                int c = 0;

                while (rs.next()) { // ✅
                    c++;
                    String returnTxt = (rs.getDate("return_date") == null)
                            ? "NON RENDU"
                            : rs.getDate("return_date").toString();

                    section.getChildren().add(row(
                            "#" + rs.getInt("id") + " | " +
                            rs.getString("username") + " → " +
                            rs.getString("title") + " | " +
                            rs.getDate("borrow_date") + " | " + returnTxt
                    ));
                }

                if (c > 0) box.getChildren().add(section);
                return c;
            }
        }
    }

    // ================= MENU =================
    @FXML public void loadHome(ActionEvent e) { showMessage("Accueil du tableau de bord"); }
    @FXML public void loadBooks(ActionEvent e) { loadPage("/design/book.fxml"); }
    @FXML public void loadCategories(ActionEvent e) { loadPage("/design/category.fxml"); }
    @FXML public void loadUsers(ActionEvent e) { loadPage("/design/user.fxml"); }
    @FXML public void loadBorrowings(ActionEvent e) { loadPage("/design/borrow.fxml"); }

    @FXML
    public void logout(ActionEvent e) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/design/login.fxml"));
            Stage stage = (Stage) contentPane.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Connexion");
            stage.show();
        } catch (Exception ex) {
            ex.printStackTrace();
            showMessage("Erreur logout.");
        }
    }

    private void loadPage(String fxml) {
        try {
            Parent page = FXMLLoader.load(getClass().getResource(fxml));
            contentPane.getChildren().clear();
            contentPane.getChildren().add(page);
        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Erreur chargement : " + fxml);
        }
    }

    // ================= UI HELPERS =================
    private void showMessage(String msg) {
        Label l = new Label(msg);
        l.getStyleClass().add("wood-empty");
        contentPane.getChildren().setAll(l);
    }

    private Label title(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("wood-h1");
        return l;
    }

    private VBox section(String t) {
        VBox v = new VBox(6);
        Label l = new Label(t);
        l.getStyleClass().add("wood-card2-title");
        v.getChildren().add(l);
        return v;
    }

    private Label row(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("wood-empty");
        return l;
    }

    private Label info(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("wood-h2");
        return l;
    }
}

