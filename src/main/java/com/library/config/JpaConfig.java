package com.library.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA configuration that enables Spring Data auditing.
 * Activates {@link org.springframework.data.annotation.CreatedDate} and
 * {@link org.springframework.data.annotation.LastModifiedDate} population
 * for all entities that extend {@link com.library.common.audit.Auditable}.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
