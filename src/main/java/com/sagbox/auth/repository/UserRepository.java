package com.sagbox.auth.repository;

import com.sagbox.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for User entity.
 *
 * JpaRepository<User, String> means:
 *   - Entity type = User
 *   - Primary key type = String (UUID)
 *
 * You get these methods for free (no implementation needed):
 *   save(), findById(), findAll(), deleteById(), count(), etc.
 *
 * Custom methods: just declare the method signature.
 * Spring reads the method name and generates the SQL query.
 *   findByEmail → SELECT * FROM users WHERE email = ?
 *   existsByEmail → SELECT COUNT(*) > 0 FROM users WHERE email = ?
 */
@Repository
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByIdIn(List<String> ids);
}
