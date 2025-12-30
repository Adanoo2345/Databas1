package se.kth.adanoo.databas1.model.dao;

import se.kth.adanoo.databas1.model.Author;
import se.kth.adanoo.databas1.model.Book;

import java.sql.Connection;
import java.sql.Date;              // JDBC Date
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;             // <-- för setNull(Types.DATE)

import java.time.LocalDate;

import java.util.ArrayList;
import java.util.List;

/**
 * JDBC-implementation av LibraryDAO.
 * - Inga wildcard-importer (undviker Date-krockar)
 * - Alla statements/resultset stängs med try-with-resources
 * - addBook körs som transaktion (commit/rollback)
 */
public class LibraryDAOImpl implements LibraryDAO {

    // Ändra vid behov
    private static final String URL = "jdbc:mysql://localhost:3306/librarydb";
    private static final String USER = "library_client";
    private static final String PASS = "password";

    private final Connection conn;

    public LibraryDAOImpl() throws SQLException {
        this.conn = DriverManager.getConnection(URL, USER, PASS);
        this.conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
    }

    // =========================
    // A) SÖK
    // =========================

    @Override
    public List<Book> searchBooksByTitle(String title) {
        String sql = """
            SELECT b.isbn, b.title, COALESCE(AVG(r.score), 0) AS avgRating
            FROM Book b
            LEFT JOIN Rating r ON r.isbn = b.isbn
            WHERE b.title LIKE ?
            GROUP BY b.isbn, b.title
            ORDER BY b.title
        """;
        return searchBooksLike(sql, "%" + title + "%");
    }

    @Override
    public List<Book> searchBooksByIsbn(String isbn) {
        String sql = """
            SELECT b.isbn, b.title, COALESCE(AVG(r.score), 0) AS avgRating
            FROM Book b
            LEFT JOIN Rating r ON r.isbn = b.isbn
            WHERE b.isbn LIKE ?
            GROUP BY b.isbn, b.title
            ORDER BY b.title
        """;
        return searchBooksLike(sql, "%" + isbn + "%");
    }

    @Override
    public List<Book> searchBooksByAuthor(String authorName) {
        String sql = """
            SELECT b.isbn, b.title, COALESCE(AVG(r.score), 0) AS avgRating
            FROM Book b
            JOIN BookAuthor ba ON ba.isbn = b.isbn
            JOIN Author a ON a.author_id = ba.author_id
            LEFT JOIN Rating r ON r.isbn = b.isbn
            WHERE a.name LIKE ?
            GROUP BY b.isbn, b.title
            ORDER BY b.title
        """;
        return searchBooksLike(sql, "%" + authorName + "%");
    }

    @Override
    public List<Book> searchBooksByGenre(String genre) {
        String sql = """
            SELECT b.isbn, b.title, COALESCE(AVG(r.score), 0) AS avgRating
            FROM Book b
            JOIN BookGenre bg ON bg.isbn = b.isbn
            JOIN Genre g ON g.genre_id = bg.genre_id
            LEFT JOIN Rating r ON r.isbn = b.isbn
            WHERE g.name LIKE ?
            GROUP BY b.isbn, b.title
            ORDER BY b.title
        """;
        return searchBooksLike(sql, "%" + genre + "%");
    }

    @Override
    public List<Book> searchBooksByRating(int rating) {
        // Böcker som har minst ett betyg == rating
        String sql = """
            SELECT b.isbn, b.title, COALESCE(AVG(r2.score), 0) AS avgRating
            FROM Book b
            JOIN Rating r ON r.isbn = b.isbn
            LEFT JOIN Rating r2 ON r2.isbn = b.isbn
            WHERE r.score = ?
            GROUP BY b.isbn, b.title
            ORDER BY b.title
        """;

        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rating);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(new Book(
                            rs.getString("isbn"),
                            rs.getString("title"),
                            rs.getDouble("avgRating")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Sökning på betyg misslyckades: " + e.getMessage(), e);
        }
        return books;
    }

    private List<Book> searchBooksLike(String sql, String param) {
        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(new Book(
                            rs.getString("isbn"),
                            rs.getString("title"),
                            rs.getDouble("avgRating")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Sökning misslyckades: " + e.getMessage(), e);
        }
        return books;
    }

    // =========================
    // B) LÄGG TILL BOK (TRANSAKTION)
    // =========================

    @Override
    public void addBook(Book book) {
        if (book == null) throw new IllegalArgumentException("Book är null.");
        if (book.getIsbn() == null || book.getIsbn().isBlank()) throw new IllegalArgumentException("ISBN saknas.");
        if (book.getTitle() == null || book.getTitle().isBlank()) throw new IllegalArgumentException("Titel saknas.");

        String insertBook = "INSERT INTO Book (isbn, title) VALUES (?, ?)";
        String findAuthor = "SELECT author_id FROM Author WHERE name = ?";
        String insertAuthor = "INSERT INTO Author (name, birthdate) VALUES (?, ?)";
        String linkBookAuthor = "INSERT INTO BookAuthor (isbn, author_id) VALUES (?, ?)";

        String findGenre = "SELECT genre_id FROM Genre WHERE name = ?";
        String insertGenre = "INSERT INTO Genre (name) VALUES (?)";
        String linkBookGenre = "INSERT INTO BookGenre (isbn, genre_id) VALUES (?, ?)";

        boolean oldAuto;
        try {
            oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);

            // 1) Insert book
            try (PreparedStatement ps = conn.prepareStatement(insertBook)) {
                ps.setString(1, book.getIsbn());
                ps.setString(2, book.getTitle());
                ps.executeUpdate();
            }

            // 2) Authors
            if (book.getAuthors() != null) {
                for (Author a : book.getAuthors()) {
                    if (a == null || a.getName() == null || a.getName().isBlank()) continue;

                    int authorId = findOrCreateAuthor(findAuthor, insertAuthor, a.getName().trim(), a.getBirthdate());

                    try (PreparedStatement ps = conn.prepareStatement(linkBookAuthor)) {
                        ps.setString(1, book.getIsbn());
                        ps.setInt(2, authorId);
                        ps.executeUpdate();
                    }
                }
            }

            // 3) Genres
            if (book.getGenres() != null) {
                for (String g : book.getGenres()) {
                    if (g == null || g.isBlank()) continue;

                    int genreId = findOrCreateGenre(findGenre, insertGenre, g.trim());

                    try (PreparedStatement ps = conn.prepareStatement(linkBookGenre)) {
                        ps.setString(1, book.getIsbn());
                        ps.setInt(2, genreId);
                        ps.executeUpdate();
                    }
                }
            }

            conn.commit();
            conn.setAutoCommit(oldAuto);

        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Misslyckades att lägga till bok: " + e.getMessage(), e);
        }
    }

    private int findOrCreateAuthor(String findSql, String insertSql, String name, LocalDate birthdate) throws SQLException {
        // 1) försök hitta
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("author_id");
                }
            }
        }

        // 2) skapa ny
        try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);

            if (birthdate == null) {
                ps.setNull(2, Types.DATE);
            } else {
                ps.setDate(2, Date.valueOf(birthdate)); // java.sql.Date
            }

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Kunde inte skapa author: " + name);
    }

    private int findOrCreateGenre(String findSql, String insertSql, String name) throws SQLException {
        // 1) försök hitta
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("genre_id");
                }
            }
        }

        // 2) skapa ny
        try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Kunde inte skapa genre: " + name);
    }

    // =========================
    // C) BETYGSÄTT
    // =========================

    @Override
    public void rateBook(String isbn, int rating) {
        if (isbn == null || isbn.isBlank()) throw new IllegalArgumentException("ISBN saknas.");
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Betyg måste vara 1–5.");

        String sql = "INSERT INTO Rating (isbn, score) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            ps.setInt(2, rating);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Misslyckades att spara betyg: " + e.getMessage(), e);
        }
    }

    // =========================
    // D) DETALJER (FÖRFATTARE)
    // =========================

    @Override
    public List<Author> getAuthorsForBook(String isbn) {
        if (isbn == null || isbn.isBlank()) throw new IllegalArgumentException("ISBN saknas.");

        String sql = """
            SELECT a.author_id, a.name, a.birthdate
            FROM Author a
            JOIN BookAuthor ba ON ba.author_id = a.author_id
            WHERE ba.isbn = ?
            ORDER BY a.name
        """;

        List<Author> authors = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("author_id");
                    String name = rs.getString("name");

                    Date bd = rs.getDate("birthdate"); // java.sql.Date
                    LocalDate birthdate = (bd == null) ? null : bd.toLocalDate();

                    authors.add(new Author(id, name, birthdate));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Misslyckades att hämta författare: " + e.getMessage(), e);
        }
        return authors;
    }

    // =========================
    // Close
    // =========================

    @Override
    public void close() {
        try {
            conn.close();
        } catch (SQLException ignored) {
        }
    }
}
