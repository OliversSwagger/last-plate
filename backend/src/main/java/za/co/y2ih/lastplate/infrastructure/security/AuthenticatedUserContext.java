package za.co.y2ih.lastplate.infrastructure.security;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;

/**
 * Request-scoped holder for the authenticated application user.
 *
 * <p>Populated by {@link UserResolutionFilter} after JWT validation.
 * Services access the current user via this bean rather than
 * reading directly from the security context.</p>
 */
@Component
@RequestScope
public class AuthenticatedUserContext {

    private User user;

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public boolean isAuthenticated() {
        return user != null;
    }
}
