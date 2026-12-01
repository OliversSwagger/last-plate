package za.co.y2ih.lastplate.infrastructure.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;

/**
 * Records notification intent after the originating business transaction has committed.
 *
 * <p>Failures here are logged and swallowed on purpose: an email problem must never
 * surface to, or reverse, a committed donation transaction. A new transaction is used
 * explicitly because the original one has already completed.</p>
 */
@Component
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final OrganisationRepository organisationRepository;
    private final NotificationRepository notificationRepository;
    private final TransactionTemplate newTransaction;

    public NotificationService(OrganisationRepository organisationRepository,
                               NotificationRepository notificationRepository,
                               PlatformTransactionManager transactionManager) {
        this.organisationRepository = organisationRepository;
        this.notificationRepository = notificationRepository;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNotificationRequested(NotificationRequestedEvent event) {
        try {
            newTransaction.executeWithoutResult(status ->
                    organisationRepository.findById(event.organisationId()).ifPresent(org ->
                            notificationRepository.save(new Notification(
                                    org.getContactEmail(), event.eventType(),
                                    event.subject(), event.body()))));
        } catch (RuntimeException e) {
            log.error("Could not record notification {} for organisation {}",
                    event.eventType(), event.organisationId(), e);
        }
    }
}
