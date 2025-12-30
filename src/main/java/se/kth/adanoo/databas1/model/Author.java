package se.kth.adanoo.databas1.model;

import java.time.LocalDate;

public class Author {
    private final int id;
    private final String name;
    private final LocalDate birthdate;

    public Author(int id, String name, LocalDate birthdate) {
        this.id = id;
        this.name = name;
        this.birthdate = birthdate;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public LocalDate getBirthdate() {
        return birthdate;
    }

    @Override
    public String toString() {
        // Bra för dialogs/listor: visar namnet
        return name;
    }
}
