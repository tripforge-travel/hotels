package travel.tripforge.hotels.holds;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Frees units of holds that were not confirmed in time. Safe to run on every replica. */
@Component
public class HoldExpiryJob {

    private final HoldService holds;

    public HoldExpiryJob(HoldService holds) {
        this.holds = holds;
    }

    @Scheduled(fixedDelayString = "${holds.sweep-interval:PT1M}", initialDelayString = "${holds.sweep-interval:PT1M}")
    public void sweep() {
        holds.expireStale();
    }
}
