package travel.tripforge.hotels.holds;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Runs the real Flyway schema on H2; transactions are the service's own (no test transaction). */
@DataJpaTest(properties = "holds.ttl=15m")
@Import({HoldService.class, HoldServiceTest.Config.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class HoldServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 12);

    @TestConfiguration
    @EnableConfigurationProperties(HoldProperties.class)
    static class Config {
        @Bean
        MutableClock clock() {
            return new MutableClock(Instant.parse("2027-03-01T10:00:00Z"));
        }
    }

    @Autowired
    HoldService service;
    @Autowired
    HoldRepository holds;
    @Autowired
    InventoryDayRepository days;
    @Autowired
    MutableClock clock;
    @MockBean
    CapacityProvider capacity;

    @BeforeEach
    void setUp() {
        holds.deleteAll();
        days.deleteAll();
        when(capacity.capacityOf(anyString())).thenReturn(OptionalInt.of(5));
    }

    @Test
    void placingAHoldReducesAvailability() {
        Hold hold = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 2);

        assertThat(hold.getStatus()).isEqualTo(HoldStatus.HELD);
        assertThat(hold.getExpiresAt()).isEqualTo(clock.instant().plus(Duration.ofMinutes(15)));
        assertThat(service.available(Map.of("ITEM1", 5, "ITEM2", 5), DAY, DAY.plusDays(1)))
                .containsEntry("ITEM1", 3)
                .containsEntry("ITEM2", 5);
    }

    @Test
    void rejectsAHoldWhenNotEnoughUnitsAreLeft() {
        service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 4);

        assertThatThrownBy(() -> service.place("b-2", "ITEM1", DAY, DAY.plusDays(1), 2))
                .isInstanceOf(HoldExceptions.NotAvailable.class);
        assertThat(holds.count()).isEqualTo(1);
    }

    @Test
    void multiDayHoldReservesEveryDayAndAvailabilityIsTheBusiestDay() {
        service.place("b-1", "ITEM1", DAY, DAY.plusDays(3), 1);
        service.place("b-2", "ITEM1", DAY.plusDays(1), DAY.plusDays(2), 3);

        assertThat(days.count()).isEqualTo(3);
        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(3))).containsEntry("ITEM1", 1);
        assertThat(service.available(Map.of("ITEM1", 5), DAY.plusDays(2), DAY.plusDays(3))).containsEntry("ITEM1", 4);
    }

    @Test
    void confirmKeepsUnitsAndReleaseFreesThem() {
        Hold hold = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 2);

        assertThat(service.confirm(hold.getId()).getStatus()).isEqualTo(HoldStatus.CONFIRMED);
        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(1))).containsEntry("ITEM1", 3);

        assertThat(service.release(hold.getId()).getStatus()).isEqualTo(HoldStatus.RELEASED);
        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(1))).containsEntry("ITEM1", 5);
    }

    @Test
    void releasingTwiceFreesUnitsOnce() {
        Hold first = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 2);
        service.place("b-2", "ITEM1", DAY, DAY.plusDays(1), 1);

        service.release(first.getId());
        service.release(first.getId());

        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(1))).containsEntry("ITEM1", 4);
    }

    @Test
    void confirmingAnExpiredHoldFailsAndFreesTheUnits() {
        Hold hold = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 2);
        clock.advance(Duration.ofMinutes(16));

        assertThatThrownBy(() -> service.confirm(hold.getId())).isInstanceOf(HoldExceptions.HoldConflict.class);
        assertThat(holds.findById(hold.getId()).orElseThrow().getStatus()).isEqualTo(HoldStatus.EXPIRED);
        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(1))).containsEntry("ITEM1", 5);
    }

    @Test
    void confirmingAReleasedHoldIsAConflict() {
        Hold hold = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 1);
        service.release(hold.getId());

        assertThatThrownBy(() -> service.confirm(hold.getId())).isInstanceOf(HoldExceptions.HoldConflict.class);
    }

    @Test
    void sweepExpiresOnlyStaleUnconfirmedHolds() {
        Hold stale = service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 1);
        Hold confirmed = service.place("b-2", "ITEM1", DAY, DAY.plusDays(1), 1);
        service.confirm(confirmed.getId());
        clock.advance(Duration.ofMinutes(20));
        Hold fresh = service.place("b-3", "ITEM1", DAY, DAY.plusDays(1), 1);

        assertThat(service.expireStale()).isEqualTo(1);

        assertThat(holds.findById(stale.getId()).orElseThrow().getStatus()).isEqualTo(HoldStatus.EXPIRED);
        assertThat(holds.findById(confirmed.getId()).orElseThrow().getStatus()).isEqualTo(HoldStatus.CONFIRMED);
        assertThat(holds.findById(fresh.getId()).orElseThrow().getStatus()).isEqualTo(HoldStatus.HELD);
        assertThat(service.available(Map.of("ITEM1", 5), DAY, DAY.plusDays(1))).containsEntry("ITEM1", 3);
    }

    @Test
    void releaseBookingReleasesAllItsActiveHolds() {
        service.place("b-1", "ITEM1", DAY, DAY.plusDays(1), 1);
        Hold second = service.place("b-1", "ITEM2", DAY, DAY.plusDays(1), 2);
        service.confirm(second.getId());
        service.place("b-2", "ITEM1", DAY, DAY.plusDays(1), 1);

        assertThat(service.releaseBooking("b-1")).isEqualTo(2);
        assertThat(service.releaseBooking("b-1")).isZero();
        assertThat(service.available(Map.of("ITEM1", 5, "ITEM2", 5), DAY, DAY.plusDays(1)))
                .containsEntry("ITEM1", 4)
                .containsEntry("ITEM2", 5);
    }

    @Test
    void unknownItemIsNotFound() {
        when(capacity.capacityOf("NOPE")).thenReturn(OptionalInt.empty());

        assertThatThrownBy(() -> service.place("b-1", "NOPE", DAY, DAY.plusDays(1), 1))
                .isInstanceOf(HoldExceptions.ItemNotFound.class);
    }

    @Test
    void rejectsAnEmptyDateRange() {
        assertThatThrownBy(() -> service.place("b-1", "ITEM1", DAY, DAY, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
