package za.co.y2ih.lastplate.infrastructure.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Development sender: records that an email would have been sent. Does NOT deliver anything.
 * Neither the recipient address nor the body is logged.
 */
@Component
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String to, String subject, String body) {
        log.info("Email NOT delivered (logging sender active). subject='{}'", subject);
    }
}
