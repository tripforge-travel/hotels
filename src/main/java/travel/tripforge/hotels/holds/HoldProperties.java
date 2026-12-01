package travel.tripforge.hotels.holds;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param ttl          how long a hold lasts before it expires unless confirmed
 * @param sweepBatch   how many expired holds one sweep releases at most
 */
@ConfigurationProperties("holds")
public record HoldProperties(@DefaultValue("15m") Duration ttl, @DefaultValue("500") int sweepBatch) {
}
