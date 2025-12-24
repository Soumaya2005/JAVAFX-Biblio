package application;

import javafx.beans.property.*;
import java.time.LocalDate;

public class Borrowing {
    private IntegerProperty id;
    private StringProperty user;
    private StringProperty book;
    private ObjectProperty<LocalDate> borrowDate;
    private ObjectProperty<LocalDate> returnDate;

    public Borrowing(int id, String user, String book, LocalDate borrowDate, LocalDate returnDate) {
        this.id = new SimpleIntegerProperty(id);
        this.user = new SimpleStringProperty(user);
        this.book = new SimpleStringProperty(book);
        this.borrowDate = new SimpleObjectProperty<>(borrowDate);
        this.returnDate = new SimpleObjectProperty<>(returnDate);
    }

    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public IntegerProperty idProperty() { return id; }

    public String getUser() { return user.get(); }
    public void setUser(String user) { this.user.set(user); }
    public StringProperty userProperty() { return user; }

    public String getBook() { return book.get(); }
    public void setBook(String book) { this.book.set(book); }
    public StringProperty bookProperty() { return book; }

    public LocalDate getBorrowDate() { return borrowDate.get(); }
    public void setBorrowDate(LocalDate date) { this.borrowDate.set(date); }
    public ObjectProperty<LocalDate> borrowDateProperty() { return borrowDate; }

    public LocalDate getReturnDate() { return returnDate.get(); }
    public void setReturnDate(LocalDate date) { this.returnDate.set(date); }
    public ObjectProperty<LocalDate> returnDateProperty() { return returnDate; }
}
