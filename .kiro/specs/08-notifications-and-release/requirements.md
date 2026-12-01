# Specification 08 – Notifications and Release
## requirements.md

**Status:** Approved by Product Owner for direct implementation (design.md not produced)
**Priority:** P0
**Depends on:** Specs 02, 05, 06, 07

## Part A – Notifications (implemented in code)

### FR-08-01: Notification intent is recorded only after commit
- Business services publish a `NotificationRequestedEvent` inside their transaction
- The event becomes an outbox row only after that transaction commits
- A rolled-back operation produces no notification
- A failure to record or send a notification never reverses or fails the committed operation

### FR-08-02: Delivery with retry
- A scheduled dispatcher sends due PENDING notifications
- Failure schedules a retry with linear back-off (1, 2, 3, 4 minutes); after 5 attempts the notification is FAILED and is not retried automatically
- Delivery goes through an `EmailSender` port. The Amazon SES adapter is NOT included: it needs the AWS SDK, which is not yet an approved dependency. `LoggingEmailSender` is the default and delivers nothing

### FR-08-03: Events that notify
| Event | Recipient organisation |
|---|---|
| Organisation approved / rejected / more information requested / suspended / reactivated | The organisation |
| Donation request submitted | Provider |
| Request approved / rejected | Consumer |
| Approved request cancelled | Provider |
| Provider confirmed handover | Consumer |
| Handover completed (with or without discrepancy) | Provider and consumer |

### FR-08-04: Content rules
- Emails never contain the exact collection address; recipients are told to sign in
- The recipient address and body are never written to logs

### Not yet covered
- Organisation registration and verification-submitted emails (TIP lists registration notifications)
- A UI for administrators to see FAILED notifications
- Per-user opt-out

## Part B – Release (manual work, see tasks.md)
AWS provisioning, production configuration, SES sending, hosting and the demonstration data are outside what can be done in the repository. They are listed as tasks for the Product Owner.
