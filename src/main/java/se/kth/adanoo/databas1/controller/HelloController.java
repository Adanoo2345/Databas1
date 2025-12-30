package se.kth.adanoo.databas1.controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import se.kth.adanoo.databas1.model.dao.LibraryDAO;
import se.kth.adanoo.databas1.model.dao.LibraryDAOImpl;
import se.kth.adanoo.databas1.model.Author;
import se.kth.adanoo.databas1.model.Book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class HelloController {

    // ====== TABLEVIEW ======
    @FXML private TableView<Book> bookTable;
    @FXML private TableColumn<Book, String> colIsbn;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, Number> colRating;

    // ====== SEARCH UI ======
    @FXML private TextField searchField;
    @FXML private ChoiceBox<String> searchTypeChoice;
    @FXML private Button searchButton;

    // ====== ACTION BUTTONS ======
    @FXML private Button addBookButton;
    @FXML private Button rateBookButton;
    @FXML private Button detailsButton;

    // ====== DATA ======
    private final ObservableList<Book> tableData = FXCollections.observableArrayList();

    // Controller känner bara till interfacet (men vi skapar impl här)
    private LibraryDAO dao;

    @FXML
    private void initialize() {
        // TableView setup
        bookTable.setItems(tableData);

        // Kopplar kolumnerna till getters i Book: getIsbn(), getTitle(), getAverageRating()
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colRating.setCellValueFactory(new PropertyValueFactory<>("averageRating"));

        // Search types (A)
        searchTypeChoice.setItems(FXCollections.observableArrayList(
                "Titel", "ISBN", "Författare", "Genre", "Betyg"
        ));
        searchTypeChoice.getSelectionModel().selectFirst();

        // DAO init
        try {
            dao = new LibraryDAOImpl();
        } catch (Exception e) {
            showError("Databasfel", "Kunde inte ansluta till databasen.", e.getMessage());
            disableUI(true);
            return;
        }

        // Selection handling (D + C)
        bookTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            boolean selected = newV != null;
            rateBookButton.setDisable(!selected);
            detailsButton.setDisable(!selected);
        });

        // initial state
        rateBookButton.setDisable(true);
        detailsButton.setDisable(true);
    }

    // =========================
    // A) Sök böcker
    // =========================
    @FXML
    private void onSearch() {
        String query = (searchField.getText() == null) ? "" : searchField.getText().trim();
        if (query.isEmpty()) {
            showInfo("Sök", "Skriv något att söka på.");
            return;
        }

        String type = searchTypeChoice.getValue();

        Task<List<Book>> task = new Task<>() {
            @Override
            protected List<Book> call() throws Exception {
                return switch (type) {
                    case "Titel" -> dao.searchBooksByTitle(query);
                    case "ISBN" -> dao.searchBooksByIsbn(query);
                    case "Författare" -> dao.searchBooksByAuthor(query);
                    case "Genre" -> dao.searchBooksByGenre(query);
                    case "Betyg" -> {
                        int rating;
                        try {
                            rating = Integer.parseInt(query);
                        } catch (NumberFormatException nfe) {
                            throw new IllegalArgumentException("Betyg måste vara en siffra (1–5).");
                        }
                        yield dao.searchBooksByRating(rating);
                    }
                    default -> dao.searchBooksByTitle(query);
                };
            }
        };

        runDbTask(task, books -> {
            tableData.setAll(books);
            if (books.isEmpty()) showInfo("Sökresultat", "Inga träffar.");
        });
    }

    // =========================
    // B) Lägg till bok (Dialog)
    // =========================
    @FXML
    private void onAddBook() {
        Dialog<Book> dialog = new Dialog<>();
        dialog.setTitle("Lägg till bok");
        dialog.setHeaderText("Fyll i ISBN och titel. Ange författare och genre.");

        ButtonType addBtn = new ButtonType("Lägg till", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addBtn, ButtonType.CANCEL);

        TextField isbnField = new TextField();
        isbnField.setPromptText("13 tecken (t.ex. 978...)");

        TextField titleField = new TextField();
        titleField.setPromptText("Titel");

        TextField authorsField = new TextField();
        authorsField.setPromptText("Författare (komma-separerade namn)");

        TextField genresField = new TextField();
        genresField.setPromptText("Genre (komma-separerade)");

        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(new Label("ISBN:"), 0, 0);
        grid.add(isbnField, 1, 0);

        grid.add(new Label("Titel:"), 0, 1);
        grid.add(titleField, 1, 1);

        grid.add(new Label("Författare:"), 0, 2);
        grid.add(authorsField, 1, 2);

        grid.add(new Label("Genre:"), 0, 3);
        grid.add(genresField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Node addButtonNode = dialog.getDialogPane().lookupButton(addBtn);
        addButtonNode.setDisable(true);

        Runnable validate = () -> {
            boolean ok = !isbnField.getText().trim().isEmpty()
                    && !titleField.getText().trim().isEmpty();
            addButtonNode.setDisable(!ok);
        };

        isbnField.textProperty().addListener((o, a, b) -> validate.run());
        titleField.textProperty().addListener((o, a, b) -> validate.run());

        dialog.setResultConverter(button -> {
            if (button != addBtn) return null;

            String isbn = isbnField.getText().trim();
            String title = titleField.getText().trim();

            List<Author> authors = new ArrayList<>();
            for (String a : authorsField.getText().split(",")) {
                String name = a.trim();
                if (!name.isEmpty()) {
                    // id = 0 här, DAO:n får lösa koppling/skapande
                    authors.add(new Author(0, name, null));
                }
            }

            List<String> genres = new ArrayList<>();
            for (String g : genresField.getText().split(",")) {
                String name = g.trim();
                if (!name.isEmpty()) genres.add(name);
            }

            // averageRating = 0.0 vid ny bok
            return new Book(isbn, title, 0.0, authors, genres);
        });

        Optional<Book> result = dialog.showAndWait();
        if (result.isEmpty()) return;

        Book newBook = result.get();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                dao.addBook(newBook); // ska vara transaktion i DAO
                return null;
            }
        };

        runDbTask(task, v -> showInfo("Lägg till bok", "Boken lades till."));
    }

    // =========================
    // C) Betygsätt bok (Dialog)
    // =========================
    @FXML
    private void onRateBook() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showInfo("Betyg", "Välj en bok först.");
            return;
        }

        ChoiceBox<Integer> choice = new ChoiceBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        choice.getSelectionModel().select(4);

        Dialog<Integer> dialog = new Dialog<>();
        dialog.setTitle("Betygsätt bok");
        dialog.setHeaderText("Sätt betyg för: " + selected.getTitle());

        ButtonType okBtn = new ButtonType("Spara", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okBtn, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(choice);

        dialog.setResultConverter(btn -> btn == okBtn ? choice.getValue() : null);

        Optional<Integer> res = dialog.showAndWait();
        if (res.isEmpty()) return;

        int rating = res.get();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                dao.rateBook(selected.getIsbn(), rating);
                return null;
            }
        };

        runDbTask(task, v -> showInfo("Betyg", "Betyg sparat."));
    }

    // =========================
    // D) Visa författare (Alert)
    // =========================
    @FXML
    private void onDetails() {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showInfo("Detaljer", "Välj en bok först.");
            return;
        }

        Task<List<Author>> task = new Task<>() {
            @Override
            protected List<Author> call() throws Exception {
                return dao.getAuthorsForBook(selected.getIsbn());
            }
        };

        runDbTask(task, authors -> {
            StringBuilder sb = new StringBuilder();
            if (authors.isEmpty()) {
                sb.append("Inga författare kopplade.");
            } else {
                for (Author a : authors) {
                    sb.append("• ").append(a.getName());
                    if (a.getBirthdate() != null) {
                        sb.append(" (").append(a.getBirthdate()).append(")");
                    }
                    sb.append("\n");
                }
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Författare");
            alert.setHeaderText(selected.getTitle());
            alert.setContentText(sb.toString());
            alert.showAndWait();
        });
    }

    // =========================
    // Stäng DB-connection vid exit
    // =========================
    public void shutdown() {
        if (dao != null) {
            try {
                dao.close();
            } catch (Exception ignored) { }
        }
    }

    // =========================
    // DB Task helper
    // =========================
    private <T> void runDbTask(Task<T> task, Consumer<T> onSuccess) {
        disableUI(true);

        task.setOnSucceeded(e -> {
            disableUI(false);
            onSuccess.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            disableUI(false);
            Throwable ex = task.getException();
            showError("Fel", "Databasanrop misslyckades.", ex == null ? "Okänt fel" : ex.getMessage());
        });

        Thread th = new Thread(task);
        th.setDaemon(true);
        th.start();
    }

    private void disableUI(boolean disabled) {
        if (searchButton != null) searchButton.setDisable(disabled);
        if (addBookButton != null) addBookButton.setDisable(disabled);

        boolean hasSelection = bookTable != null && bookTable.getSelectionModel().getSelectedItem() != null;
        if (rateBookButton != null) rateBookButton.setDisable(disabled || !hasSelection);
        if (detailsButton != null) detailsButton.setDisable(disabled || !hasSelection);
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void showError(String title, String header, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(header);
        a.setContentText(msg);
        a.showAndWait();
    }
}
