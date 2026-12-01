package za.co.y2ih.lastplate.modules.identity.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByCognitoSubject(String cognitoSubject);

    Optional<User> findByEmail(String email);
}
