package se.kth.adanoo.databas1.model.dao;

import se.kth.adanoo.databas1.model.Author;
import se.kth.adanoo.databas1.model.Book;

import java.util.List;

public interface LibraryDAO {

    // A) Sök
    List<Book> searchBooksByTitle(String title);
    List<Book> searchBooksByIsbn(String isbn);
    List<Book> searchBooksByAuthor(String authorName);
    List<Book> searchBooksByGenre(String genre);
    List<Book> searchBooksByRating(int rating);

    // B) Lägg till bok (ska vara transaktion)
    void addBook(Book book);

    // C) Betygsätt bok
    void rateBook(String isbn, int rating);

    // D) Visa detaljer (författare)
    List<Author> getAuthorsForBook(String isbn);

    // Stäng connection vid exit
    void close();
}
