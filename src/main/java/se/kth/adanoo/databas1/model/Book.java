package se.kth.adanoo.databas1.model;

import java.util.ArrayList;
import java.util.List;

public class Book {
    private final String isbn;
    private final String title;

    // Behövs för A (genre-sök) och D (visa författare)
    private final List<Author> authors;
    private final List<String> genres;

    // Behövs för A (betyg-sök) / visning
    private final double averageRating;

    public Book(String isbn, String title, double averageRating) {
        this(isbn, title, averageRating, new ArrayList<>(), new ArrayList<>());
    }

    public Book(String isbn, String title, double averageRating,
                List<Author> authors, List<String> genres) {
        this.isbn = isbn;
        this.title = title;
        this.averageRating = averageRating;
        this.authors = (authors == null) ? new ArrayList<>() : authors;
        this.genres = (genres == null) ? new ArrayList<>() : genres;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public double getAvgRating() {
        return averageRating;
    }

    public List<Author> getAuthors() {
        return authors;
    }

    public List<String> getGenres() {
        return genres;
    }

    @Override
    public String toString() {
        return title + " (" + isbn + ")";
    }
}