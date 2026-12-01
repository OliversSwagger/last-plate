package za.co.y2ih.lastplate.modules.identity.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Application user record.
 *
 * <p>Links an authenticated Cognito identity (via {@code cognitoSubject})
 * to the application's user profile and organisation membership.</p>
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cognito_subject", nullable = false, unique = true)
    private String cognitoSubject;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "is_admin", nullable = false)
    private boolean admin;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {}

    public User(String cognitoSubject, String email, String displayName) {
        this.cognitoSubject = cognitoSubject;
        this.email = email;
        this.displayName = displayName;
        this.admin = false;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getCognitoSubject() { return cognitoSubject; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public boolean isAdmin() { return admin; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
        this.updatedAt = Instant.now();
    }
}
