package eu.thinkstars.tasks.service;

import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.inject.Produces;
import java.time.Clock;

/**
 * Provides the clock used for creation times and the "overdue" calculation.
 * Tests use a fixed clock instead.
 */
@ApplicationScoped
public class ClockProducer {

    @Produces
    public Clock clock() {
        return Clock.systemUTC();
    }
}
