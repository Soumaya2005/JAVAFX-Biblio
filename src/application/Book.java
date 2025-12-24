package application;

import javafx.beans.property.*;

public class Book {

    private IntegerProperty id;
    private StringProperty title;
    private StringProperty author;
    private StringProperty category;
    private IntegerProperty year;

    public Book(int id, String title, String author, String category, int year) {
        this.id = new SimpleIntegerProperty(id);
        this.title = new SimpleStringProperty(title);
        this.author = new SimpleStringProperty(author);
        this.category = new SimpleStringProperty(category);
        this.year = new SimpleIntegerProperty(year);
    }

    // ---------------- ID ----------------
    public int getId() { return id.get(); }
    public void setId(int id) { this.id.set(id); }
    public IntegerProperty idProperty() { return id; }

    // ---------------- Title ----------------
    public String getTitle() { return title.get(); }
    public void setTitle(String title) { this.title.set(title); }
    public StringProperty titleProperty() { return title; }

    // ---------------- Author ----------------
    public String getAuthor() { return author.get(); }
    public void setAuthor(String author) { this.author.set(author); }
    public StringProperty authorProperty() { return author; }

    // ---------------- Category ----------------
    public String getCategory() { return category.get(); }
    public void setCategory(String category) { this.category.set(category); }
    public StringProperty categoryProperty() { return category; }

    // ---------------- Year ----------------
    public int getYear() { return year.get(); }
    public void setYear(int year) { this.year.set(year); }
    public IntegerProperty yearProperty() { return year; }
}
