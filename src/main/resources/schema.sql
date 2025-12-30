-- =========================
-- Programmeringslaboration 1
-- HI1030 HT2025
-- Databasschema: librarydb
-- =========================

-- 1. Skapa databas
CREATE DATABASE IF NOT EXISTS librarydb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_swedish_ci;

USE librarydb;

-- =========================
-- 2. Tabeller
-- =========================

-- Book
CREATE TABLE Book (
                      isbn CHAR(13) PRIMARY KEY,
                      title VARCHAR(200) NOT NULL
);

-- Author
CREATE TABLE Author (
                        author_id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
                        birthdate DATE
);

-- M:N Book–Author
CREATE TABLE BookAuthor (
                            isbn CHAR(13) NOT NULL,
                            author_id INT NOT NULL,
                            PRIMARY KEY (isbn, author_id),
                            FOREIGN KEY (isbn) REFERENCES Book(isbn)
                                ON DELETE CASCADE,
                            FOREIGN KEY (author_id) REFERENCES Author(author_id)
                                ON DELETE CASCADE
);

-- Genre
CREATE TABLE Genre (
                       genre_id INT AUTO_INCREMENT PRIMARY KEY,
                       name VARCHAR(50) NOT NULL UNIQUE
);

-- M:N Book–Genre (flervärd genre)
CREATE TABLE BookGenre (
                           isbn CHAR(13) NOT NULL,
                           genre_id INT NOT NULL,
                           PRIMARY KEY (isbn, genre_id),
                           FOREIGN KEY (isbn) REFERENCES Book(isbn)
                               ON DELETE CASCADE,
                           FOREIGN KEY (genre_id) REFERENCES Genre(genre_id)
                               ON DELETE CASCADE
);

-- Rating
CREATE TABLE Rating (
                        rating_id INT AUTO_INCREMENT PRIMARY KEY,
                        isbn CHAR(13) NOT NULL,
                        score INT NOT NULL CHECK (score BETWEEN 1 AND 5),
                        FOREIGN KEY (isbn) REFERENCES Book(isbn)
                            ON DELETE CASCADE
);

-- =========================
-- 3. Databasanvändare
-- =========================

CREATE USER IF NOT EXISTS 'library_client'@'localhost'
IDENTIFIED BY 'password';

GRANT SELECT, INSERT, UPDATE
      ON librarydb.*
          TO 'library_client'@'localhost';

FLUSH PRIVILEGES;

-- =========================
-- 4. Testdata (valfritt)
-- =========================

INSERT INTO Author (name, birthdate)
VALUES ('Astrid Lindgren', '1907-11-14');

INSERT INTO Book (isbn, title)
VALUES ('9789129697220', 'Bröderna Lejonhjärta');

INSERT INTO BookAuthor (isbn, author_id)
VALUES ('9789129697220', 1);

INSERT INTO Genre (name)
VALUES ('Fantasy');

INSERT INTO BookGenre (isbn, genre_id)
VALUES ('9789129697220', 1);

INSERT INTO Rating (isbn, score)
VALUES ('9789129697220', 5);
