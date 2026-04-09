package com.library.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link User} entities.
 * Used primarily to validate that a user exists before adding wishlist entries.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
}
