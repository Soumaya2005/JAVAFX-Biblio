package application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class UserMenuController {

    @FXML private ListView<BookItem> booksList;
    @FXML private TextField searchField;
    @FXML private Label messageLabel;

    private int currentUserId;

    public void setCurrentUserId(int userId) {
        this.currentUserId = userId;
    }

    @FXML
    public void initialize() {
        if (booksList == null) {
            // fx:id booksList incorrect dans userMenu.fxml
            return;
        }

        booksList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(BookItem book, boolean empty) {
                super.updateItem(book, empty);

                if (empty || book == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                ImageView cover = new ImageView();
                cover.setFitWidth(70);
                cover.setFitHeight(90);
                cover.setPreserveRatio(true);

                // image_path ex: images/books/x.png (dans resources)
                try {
                    String p = book.getImagePath();
                    if (p != null && !p.isBlank()) {
                        String normalized = p.startsWith("/") ? p : "/" + p;
                        var is = getClass().getResourceAsStream(normalized);
                        if (is != null) {
                            cover.setImage(new Image(is));
                        }
                    }
                } catch (Exception ignored) {
                    // pas de crash si image introuvable
                }

                Label title = new Label(book.getTitle());
                title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #3a2212;");

                Label meta = new Label(
                        "Auteur: " + book.getAuthor() +
                        " | Catégorie: " + book.getCategory() +
                        " | Année: " + book.getYear()
                );
                meta.setStyle("-fx-text-fill: rgba(58,34,18,0.65);");

                Button borrowBtn = new Button("Emprunter");
                borrowBtn.getStyleClass().add("wood-search-btn");
                borrowBtn.setOnAction(e -> borrowBook(book.getId()));

                VBox info = new VBox(6, title, meta);
                HBox row = new HBox(12, cover, info, borrowBtn);
                row.setStyle("-fx-padding: 10; -fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 12;");
                HBox.setHgrow(info, Priority.ALWAYS);

                setGraphic(row);
            }
        });

        loadBooks(""); // charger tout
    }

    // ============ SEARCH ============
    @FXML
    public void onSearch(ActionEvent event) {
        String q = (searchField == null || searchField.getText() == null) ? "" : searchField.getText().trim();
        loadBooks(q);
    }

    private void loadBooks(String q) {
        if (booksList == null) return;

        try (Connection conn = DBConnection.getConnection()) {

            String sql =
                    "SELECT id, title, author, category, year, image_path " +
                    "FROM books " +
                    "WHERE title LIKE ? OR author LIKE ? OR category LIKE ? OR CAST(year AS CHAR) LIKE ? " +
                    "ORDER BY id DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String like = "%" + q + "%";
                ps.setString(1, like);
                ps.setString(2, like);
                ps.setString(3, like);
                ps.setString(4, like);

                List<BookItem> data = new ArrayList<>();

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        data.add(new BookItem(
                                rs.getInt("id"),
                                rs.getString("title"),
                                rs.getString("author"),
                                rs.getString("category"),
                                String.valueOf(rs.getObject("year")),   // ✅ safe int/varchar
                                rs.getString("image_path")
                        ));
                    }
                }

                booksList.getItems().setAll(data);
                setMessage("", false);
            }

        } catch (Exception e) {
            e.printStackTrace();
            setMessage("Erreur chargement livres (vérifie image_path).", true);
        }
    }

    // ============ BORROW ============
    private void borrowBook(int bookId) {
        if (currentUserId <= 0) {
            setMessage("Utilisateur non identifié. Reconnecte-toi.", true);
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {

            // 1) Vérifier si déjà emprunté
            String checkSql = "SELECT COUNT(*) FROM borrowings WHERE book_id=? AND return_date IS NULL";
            try (PreparedStatement check = conn.prepareStatement(checkSql);
                 ) {
                check.setInt(1, bookId);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        setMessage("Ce livre est déjà emprunté (non rendu).", true);
                        return;
                    }
                }
            }

            // 2) Insérer emprunt
            String insertSql =
                    "INSERT INTO borrowings(user_id, book_id, borrow_date, return_date) " +
                    "VALUES (?, ?, CURDATE(), NULL)";
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                ins.setInt(1, currentUserId);
                ins.setInt(2, bookId);
                ins.executeUpdate();
            }

            setMessage("✅ Emprunt enregistré !", false);

        } catch (Exception e) {
            e.printStackTrace();
            setMessage("❌ Erreur lors de l’emprunt.", true);
        }
    }

    // ============ LOGOUT ============
    @FXML
    public void logout(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/design/login.fxml"));
            Stage stage = (Stage) booksList.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Connexion");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setMessage(String msg, boolean error) {
        if (messageLabel == null) return;

        if (msg == null || msg.isBlank()) {
            messageLabel.setText("");
            return;
        }

        if (error) {
            messageLabel.setStyle("-fx-text-fill: #8d0f12; -fx-font-weight: bold;");
        } else {
            messageLabel.setStyle("-fx-text-fill: #0b6b2a; -fx-font-weight: bold;");
        }
        messageLabel.setText(msg);
    }

    // ======= Model interne simple =======
    public static class BookItem {
        private final int id;
        private final String title;
        private final String author;
        private final String category;
        private final String year;
        private final String imagePath;

        public BookItem(int id, String title, String author, String category, String year, String imagePath) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.category = category;
            this.year = year;
            this.imagePath = imagePath;
        }

        public int getId() { return id; }
        public String getTitle() { return title; }
        public String getAuthor() { return author; }
        public String getCategory() { return category; }
        public String getYear() { return year; }
        public String getImagePath() { return imagePath; }
    }
}
