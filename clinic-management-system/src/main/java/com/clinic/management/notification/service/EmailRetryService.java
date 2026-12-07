
package com.clinic.management.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailRetryService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailRetryService.class);

    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 1000;

    public void execute(Runnable emailOperation) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                emailOperation.run();

                if (attempt > 1) {
                    logger.info(
                            "Email delivery succeeded on attempt {}.",
                            attempt
                    );
                }

                return;

            } catch (Exception exception) {

                logger.warn(
                        "Email delivery attempt {}/{} failed.",
                        attempt,
                        MAX_ATTEMPTS,
                        exception
                );

                if (attempt == MAX_ATTEMPTS) {
                    logger.error(
                            "Email delivery failed after {} attempts.",
                            MAX_ATTEMPTS
                    );

                    throw new IllegalStateException(
                            "Email delivery failed after "
                                    + MAX_ATTEMPTS + " attempts.",
                            exception
                    );
                }

                try {
                    Thread.sleep(RETRY_DELAY_MS * attempt);

                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Email retry was interrupted.",
                            interruptedException
                    );
                }
            }
        }
    }
}
