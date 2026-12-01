package za.co.y2ih.lastplate.infrastructure.email;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationDispatcherTest {

    @Mock private NotificationRepository repository;
    @Mock private EmailSender sender;

    @InjectMocks private NotificationDispatcher dispatcher;

    private Instant now;
    private Notification notification;

    @BeforeEach
    void setUp() {
        now = Instant.now();
        notification = new Notification("to@test.com", "TEST", "Subject", "Body");
    }

    @Test
    void shouldMarkNotificationSentOnSuccess() {
        when(repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                NotificationStatus.PENDING, now)).thenReturn(List.of(notification));

        int sent = dispatcher.dispatchBatch(now);

        assertThat(sent).isEqualTo(1);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(notification.getSentAt()).isEqualTo(now);
        verify(repository).save(notification);
    }

    @Test
    void shouldKeepPendingAndScheduleRetryWhenSendFails() {
        when(repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                NotificationStatus.PENDING, now)).thenReturn(List.of(notification));
        doThrow(new RuntimeException("smtp down")).when(sender).send(anyString(), anyString(), anyString());

        int sent = dispatcher.dispatchBatch(now);

        assertThat(sent).isZero();
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(notification.getAttempts()).isEqualTo(1);
        assertThat(notification.getLastError()).isEqualTo("smtp down");
        assertThat(notification.getNextAttemptAt()).isAfter(now);
        verify(repository).save(notification);
    }

    @Test
    void shouldFailPermanentlyAfterMaximumAttempts() {
        for (int i = 0; i < Notification.MAX_ATTEMPTS; i++) {
            notification.markAttemptFailed("still down", now);
        }

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getAttempts()).isEqualTo(Notification.MAX_ATTEMPTS);
    }

    @Test
    void shouldContinueWithRemainingNotificationsAfterOneFails() {
        Notification second = new Notification("two@test.com", "TEST", "Second", "Body");
        when(repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                NotificationStatus.PENDING, now)).thenReturn(List.of(notification, second));
        doThrow(new RuntimeException("boom")).when(sender).send("to@test.com", "Subject", "Body");

        int sent = dispatcher.dispatchBatch(now);

        assertThat(sent).isEqualTo(1);
        assertThat(second.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDING);
    }
}
