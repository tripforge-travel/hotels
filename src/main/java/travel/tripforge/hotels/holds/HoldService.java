package travel.tripforge.hotels.holds;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Places, confirms and releases holds. Each hold reserves units on every day it covers; the per-day
 * {@link InventoryDay} rows are locked (in date order) so concurrent holds cannot oversell an item.
 */
@Service
public class HoldService {

    private static final Logger log = LoggerFactory.getLogger(HoldService.class);

    private final HoldRepository holds;
    private final InventoryDayRepository days;
    private final CapacityProvider capacity;
    private final HoldProperties properties;
    private final TransactionTemplate tx;
    private final Clock clock;

    public HoldService(HoldRepository holds, InventoryDayRepository days, CapacityProvider capacity,
                       HoldProperties properties, PlatformTransactionManager txManager, Clock clock) {
        this.holds = holds;
        this.days = days;
        this.capacity = capacity;
        this.properties = properties;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    /** Holds {@code quantity} units of the item for the days {@code [start, end)}. */
    public Hold place(String bookingId, String itemId, LocalDate start, LocalDate end, int quantity) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end date must be after start date");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1");
        }
        int perDay = capacity.capacityOf(itemId).orElseThrow(() -> new HoldExceptions.ItemNotFound(itemId));
        try {
            return tx.execute(s -> doPlace(bookingId, itemId, start, end, quantity, perDay));
        } catch (DataIntegrityViolationException e) {
            // Another hold created the same day row at the same time; the row exists now, so retry once.
            return tx.execute(s -> doPlace(bookingId, itemId, start, end, quantity, perDay));
        }
    }

    private Hold doPlace(String bookingId, String itemId, LocalDate start, LocalDate end, int quantity, int perDay) {
        for (LocalDate day = start; day.isBefore(end); day = day.plusDays(1)) {
            final LocalDate d = day;
            InventoryDay row = days.findForUpdate(itemId, d)
                    .orElseGet(() -> days.saveAndFlush(new InventoryDay(itemId, d)));
            int available = perDay - row.getReserved();
            if (available < quantity) {
                throw new HoldExceptions.NotAvailable(itemId, d, Math.max(0, available), quantity);
            }
            row.reserve(quantity);
        }
        Instant now = clock.instant();
        Hold hold = new Hold(bookingId, itemId, start, end, quantity, now, now.plus(properties.ttl()));
        return holds.save(hold);
    }

    public Hold confirm(UUID id) {
        Hold result = tx.execute(s -> {
            Hold hold = holds.findByIdForUpdate(id).orElseThrow(() -> new HoldExceptions.HoldNotFound(id));
            Instant now = clock.instant();
            if (hold.getStatus() == HoldStatus.CONFIRMED) {
                return hold;
            }
            if (hold.isExpired(now)) {
                free(hold, HoldStatus.EXPIRED, now);
                return hold;
            }
            if (hold.getStatus() != HoldStatus.HELD) {
                throw new HoldExceptions.HoldConflict("Hold " + id + " is " + hold.getStatus());
            }
            hold.moveTo(HoldStatus.CONFIRMED, now);
            return hold;
        });
        if (result.getStatus() == HoldStatus.EXPIRED) {
            throw new HoldExceptions.HoldConflict("Hold " + id + " expired at " + result.getExpiresAt());
        }
        return result;
    }

    /** Releases a hold (held or confirmed). Releasing a hold that is already free does nothing. */
    public Hold release(UUID id) {
        return tx.execute(s -> {
            Hold hold = holds.findByIdForUpdate(id).orElseThrow(() -> new HoldExceptions.HoldNotFound(id));
            if (hold.isActive()) {
                free(hold, HoldStatus.RELEASED, clock.instant());
            }
            return hold;
        });
    }

    /** Releases every active hold of a booking; returns how many were released. */
    public int releaseBooking(String bookingId) {
        List<UUID> ids = holds.findIdsByBooking(bookingId, EnumSet.of(HoldStatus.HELD, HoldStatus.CONFIRMED));
        ids.forEach(this::release);
        return ids.size();
    }

    /** Frees the units of holds that were not confirmed in time. */
    public int expireStale() {
        Instant now = clock.instant();
        List<UUID> ids = holds.findExpiredIds(HoldStatus.HELD, now, PageRequest.of(0, properties.sweepBatch()));
        int expired = 0;
        for (UUID id : ids) {
            Boolean done = tx.execute(s -> {
                Hold hold = holds.findByIdForUpdate(id).orElse(null);
                if (hold == null || !hold.isExpired(clock.instant())) {
                    return false;
                }
                free(hold, HoldStatus.EXPIRED, clock.instant());
                return true;
            });
            if (Boolean.TRUE.equals(done)) {
                expired++;
            }
        }
        if (expired > 0) {
            log.info("Expired {} holds", expired);
        }
        return expired;
    }

    /** Units still free per item for the days {@code [from, to)}, given each item's capacity. */
    public Map<String, Integer> available(Map<String, Integer> capacities, LocalDate from, LocalDate to) {
        Map<String, Integer> result = new HashMap<>(capacities);
        if (capacities.isEmpty()) {
            return result;
        }
        Collection<String> ids = capacities.keySet();
        for (InventoryDayRepository.PeakReservation peak : days.findPeakReservations(ids, from, to)) {
            int cap = capacities.getOrDefault(peak.getItemId(), 0);
            result.put(peak.getItemId(), Math.max(0, cap - peak.getReserved()));
        }
        return result;
    }

    private void free(Hold hold, HoldStatus next, Instant now) {
        for (LocalDate day = hold.getStartDate(); day.isBefore(hold.getEndDate()); day = day.plusDays(1)) {
            days.findForUpdate(hold.getItemId(), day).ifPresent(row -> row.free(hold.getQuantity()));
        }
        hold.moveTo(next, now);
    }
}
