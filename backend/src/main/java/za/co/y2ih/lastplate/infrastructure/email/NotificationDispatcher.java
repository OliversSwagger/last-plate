package za.co.y2ih.lastplate.infrastructure.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** Sends due notifications, recording success or scheduling a retry on failure. */
@Component
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final NotificationRepository repository;
    private final EmailSender sender;

    public NotificationDispatcher(NotificationRepository repository, EmailSender sender) {
        this.repository = repository;
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${notifications.dispatch-interval-ms:30000}")
    public void dispatchScheduled() {
        try {
            dispatchBatch(Instant.now());
        } catch (RuntimeException e) {
            log.error("Notification dispatch run failed", e);
        }
    }

    /** @return number of notifications sent successfully in this batch */
    public int dispatchBatch(Instant now) {
        List<Notification> due = repository
                .findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        NotificationStatus.PENDING, now);
        int sent = 0;
        for (Notification notification : due) {
            try {
                sender.send(notification.getRecipientEmail(), notification.getSubject(), notification.getBody());
                notification.markSent(now);
                sent++;
            } catch (RuntimeException e) {
                notification.markAttemptFailed(e.getMessage(), now);
                log.warn("Notification {} attempt {} failed; status now {}",
                        notification.getId(), notification.getAttempts(), notification.getStatus());
            }
            repository.save(notification);
        }
        return sent;
    }
}
