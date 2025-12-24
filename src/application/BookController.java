package application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class BookController {

    // TABLE
    @FXML private TableView<BookRow> tableBooks;

    @FXML private TableColumn<BookRow, Number> colId;
    @FXML private TableColumn<BookRow, String> colImage;      // miniature
    @FXML private TableColumn<BookRow, String> colTitle;
    @FXML private TableColumn<BookRow, String> colAuthor;
    @FXML private TableColumn<BookRow, String> colCategory;
    @FXML private TableColumn<BookRow, String> colYear;
    @FXML private TableColumn<BookRow, String> colImagePath;  // chemin

    // FORM
    @FXML private TextField txtTitle;
    @FXML private TextField txtAuthor;
    @FXML private TextField txtCategory;
    @FXML private TextField txtYear;
    @FXML private TextField txtImagePath;

    @FXML private Label messageLabel;

    private final ObservableList<BookRow> data = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Bind columns
        colId.setCellValueFactory(c -> c.getValue().idProperty());
        colTitle.setCellValueFactory(c -> c.getValue().titleProperty());
        colAuthor.setCellValueFactory(c -> c.getValue().authorProperty());
        colCategory.setCellValueFactory(c -> c.getValue().categoryProperty());
        colYear.setCellValueFactory(c -> c.getValue().yearProperty());
        colImagePath.setCellValueFactory(c -> c.getValue().imagePathProperty());

        // Image column uses image_path
        colImage.setCellValueFactory(c -> c.getValue().imagePathProperty());
        colImage.setCellFactory(col -> new TableCell<>() {
            private final ImageView view = new ImageView();

            {
                view.setFitWidth(55);
                view.setFitHeight(70);
                view.setPreserveRatio(true);
            }

            @Override
            protected void updateItem(String imagePath, boolean empty) {
                super.updateItem(imagePath, empty);

                if (empty) {
                    setGraphic(null);
                    return;
                }

                try {
                    if (imagePath != null && !imagePath.isBlank()) {
                        // image_path example: images/books/cahier1.png
                        Image img = new Image(getClass().getResourceAsStream("/" + imagePath));
                        view.setImage(img);
                        setGraphic(view);
                    } else {
                        setGraphic(null);
                    }
                } catch (Exception e) {
                    // image not found => no crash
                    setGraphic(null);
                }
            }
        });

        tableBooks.setItems(data);

        // Load data
        loadBooks();

        // Click row => fill form
        tableBooks.getSelectionModel().selectedItemProperty().addListener((obs, oldV, selected) -> {
            if (selected != null) {
                txtTitle.setText(selected.getTitle());
                txtAuthor.setText(selected.getAuthor());
                txtCategory.setText(selected.getCategory());
                txtYear.setText(selected.getYear());
                txtImagePath.setText(selected.getImagePath());
            }
        });
    }

    // ================= LOAD =================
    public void loadBooks() {
        data.clear();
        setMsg("");

        String sql = "SELECT id, title, author, category, year, image_path FROM books ORDER BY id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                data.add(new BookRow(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getString("category"),
                        String.valueOf(rs.getObject("year")),
                        rs.getString("image_path")
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
            setMsg("❌ Erreur chargement des livres.");
        }
    }

    // ================= ADD =================
    @FXML
    public void addBook() {
        String title = safe(txtTitle);
        String author = safe(txtAuthor);
        String category = safe(txtCategory);
        String year = safe(txtYear);
        String imagePath = safe(txtImagePath);

        if (title.isEmpty() || author.isEmpty() || category.isEmpty() || year.isEmpty()) {
            setMsg("❌ Remplis title/author/category/year.");
            return;
        }

        String sql = "INSERT INTO books(title, author, category, year, image_path) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, category);
            ps.setString(4, year);
            ps.setString(5, imagePath.isEmpty() ? null : imagePath);

            ps.executeUpdate();
            setMsgOk("✅ Livre ajouté.");
            clearForm();
            loadBooks();

        } catch (Exception e) {
            e.printStackTrace();
            setMsg("❌ Erreur ajout livre.");
        }
    }

    // ================= UPDATE =================
    @FXML
    public void updateBook() {
        BookRow selected = tableBooks.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setMsg("❌ Sélectionne un livre dans la table.");
            return;
        }

        String title = safe(txtTitle);
        String author = safe(txtAuthor);
        String category = safe(txtCategory);
        String year = safe(txtYear);
        String imagePath = safe(txtImagePath);

        if (title.isEmpty() || author.isEmpty() || category.isEmpty() || year.isEmpty()) {
            setMsg("❌ Remplis title/author/category/year.");
            return;
        }

        String sql = "UPDATE books SET title=?, author=?, category=?, year=?, image_path=? WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, category);
            ps.setString(4, year);
            ps.setString(5, imagePath.isEmpty() ? null : imagePath);
            ps.setInt(6, selected.getId());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                setMsgOk("✅ Livre modifié.");
                clearForm();
                loadBooks();
            } else {
                setMsg("❌ ID introuvable.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            setMsg("❌ Erreur modification livre.");
        }
    }

    // ================= DELETE =================
    @FXML
    public void deleteBook() {
        BookRow selected = tableBooks.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setMsg("❌ Sélectionne un livre.");
            return;
        }

        String sql = "DELETE FROM books WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, selected.getId());
            int rows = ps.executeUpdate();

            if (rows > 0) {
                setMsgOk("✅ Livre supprimé.");
                clearForm();
                loadBooks();
            } else {
                setMsg("❌ Suppression impossible.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            setMsg("❌ Erreur suppression.");
        }
    }

    // ================= HELPERS =================
    private String safe(TextField tf) {
        return tf == null || tf.getText() == null ? "" : tf.getText().trim();
    }

    private void clearForm() {
        txtTitle.clear();
        txtAuthor.clear();
        txtCategory.clear();
        txtYear.clear();
        txtImagePath.clear();
        tableBooks.getSelectionModel().clearSelection();
    }

    private void setMsg(String m) {
        if (messageLabel != null) {
            messageLabel.setStyle("-fx-text-fill: #8d0f12; -fx-font-weight: bold;");
            messageLabel.setText(m);
        }
    }

    private void setMsgOk(String m) {
        if (messageLabel != null) {
            messageLabel.setStyle("-fx-text-fill: #0b6b2a; -fx-font-weight: bold;");
            messageLabel.setText(m);
        }
    }

    // ================= MODEL =================
    public static class BookRow {
        private final SimpleIntegerProperty id = new SimpleIntegerProperty();
        private final SimpleStringProperty title = new SimpleStringProperty();
        private final SimpleStringProperty author = new SimpleStringProperty();
        private final SimpleStringProperty category = new SimpleStringProperty();
        private final SimpleStringProperty year = new SimpleStringProperty();
        private final SimpleStringProperty imagePath = new SimpleStringProperty();

        public BookRow(int id, String title, String author, String category, String year, String imagePath) {
            this.id.set(id);
            this.title.set(title);
            this.author.set(author);
            this.category.set(category);
            this.year.set(year);
            this.imagePath.set(imagePath == null ? "" : imagePath);
        }

        public int getId() { return id.get(); }
        public String getTitle() { return title.get(); }
        public String getAuthor() { return author.get(); }
        public String getCategory() { return category.get(); }
        public String getYear() { return year.get(); }
        public String getImagePath() { return imagePath.get(); }

        public SimpleIntegerProperty idProperty() { return id; }
        public SimpleStringProperty titleProperty() { return title; }
        public SimpleStringProperty authorProperty() { return author; }
        public SimpleStringProperty categoryProperty() { return category; }
        public SimpleStringProperty yearProperty() { return year; }
        public SimpleStringProperty imagePathProperty() { return imagePath; }
    }
}
