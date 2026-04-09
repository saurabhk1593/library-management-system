package com.library.user;

import com.library.common.audit.Auditable;
import jakarta.persistence.*;
import lombok.*;

/**
 * JPA entity representing a library member.
 * Users are created via database seed data ({@code V2__seed_data.sql}) and are not
 * managed through a REST API in this version.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 255)
    private String email;
}
