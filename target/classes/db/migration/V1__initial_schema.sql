-- =============================================================
-- V1__initial_schema.sql
-- Library Management System — initial schema
-- =============================================================

CREATE TABLE IF NOT EXISTS users
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    username   VARCHAR(100) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS books
(
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    title               VARCHAR(500) NOT NULL,
    author              VARCHAR(255) NOT NULL,
    isbn                VARCHAR(20)  NOT NULL,
    published_year      SMALLINT     NOT NULL,
    availability_status ENUM('AVAILABLE','BORROWED') NOT NULL DEFAULT 'AVAILABLE',
    deleted             TINYINT(1)   NOT NULL DEFAULT 0,      -- soft delete flag
    deleted_at          DATETIME(6)  NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_books_isbn (isbn),
    -- Covering index: list + filter queries
    INDEX idx_books_author_status_deleted (author, availability_status, deleted),
    -- Full-text index: search by title/author
    FULLTEXT INDEX ft_books_title_author (title, author)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS wishlists
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    book_id    BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wishlist_user_book (user_id, book_id),
    -- Fast lookup: "who wishlisted this book?" — used in notification fan-out
    INDEX idx_wishlist_book_id (book_id),
    CONSTRAINT fk_wishlist_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_book FOREIGN KEY (book_id) REFERENCES books (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification_logs
(
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    user_id    BIGINT        NOT NULL,
    book_id    BIGINT        NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    status     ENUM('PENDING','SENT','FAILED') NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_notif_user_id (user_id),
    INDEX idx_notif_book_id (book_id),
    INDEX idx_notif_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
