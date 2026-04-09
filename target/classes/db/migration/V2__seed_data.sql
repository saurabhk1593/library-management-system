-- =============================================================
-- V2__seed_data.sql
-- Seed users and sample books for development / testing
-- =============================================================

INSERT INTO users (username, email) VALUES
    ('alice', 'alice@library.com'),
    ('bob',   'bob@library.com'),
    ('carol', 'carol@library.com');

INSERT INTO books (title, author, isbn, published_year, availability_status) VALUES
    ('Clean Code',                        'Robert C. Martin',   '9780132350884', 2008, 'AVAILABLE'),
    ('The Pragmatic Programmer',          'David Thomas',       '9780135957059', 2019, 'AVAILABLE'),
    ('Designing Data-Intensive Applications', 'Martin Kleppmann', '9781449373320', 2017, 'BORROWED'),
    ('Effective Java',                    'Joshua Bloch',       '9780134685991', 2018, 'AVAILABLE'),
    ('Java Concurrency in Practice',      'Brian Goetz',        '9780321349606', 2006, 'BORROWED');

-- Alice and Bob have wishlisted the borrowed DDIA book (id=3)
INSERT INTO wishlists (user_id, book_id) VALUES (1, 3), (2, 3);
-- Carol has wishlisted "Java Concurrency in Practice" (id=5)
INSERT INTO wishlists (user_id, book_id) VALUES (3, 5);
