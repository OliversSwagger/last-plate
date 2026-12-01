package za.co.y2ih.lastplate.infrastructure.email;

import java.util.UUID;

/**
 * Published by business services inside their transaction.
 * It is only turned into an outbox row after that transaction commits, so a rolled-back
 * operation never produces an email, and an email problem never rolls back an operation.
 *
 * <p>Bodies must not contain exact addresses or other sensitive data.</p>
 */
public record NotificationRequestedEvent(
        UUID organisationId,
        String eventType,
        String subject,
        String body
) {}
