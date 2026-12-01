package travel.tripforge.hotels.holds;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryDayRepository extends JpaRepository<InventoryDay, InventoryDay.Key> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from InventoryDay d where d.id.itemId = :itemId and d.id.serviceDate = :serviceDate")
    Optional<InventoryDay> findForUpdate(String itemId, LocalDate serviceDate);

    /** The busiest day's reservation count per item, for days in {@code [from, to)}. */
    @Query("""
            select d.id.itemId as itemId, max(d.reserved) as reserved
            from InventoryDay d
            where d.id.itemId in :itemIds and d.id.serviceDate >= :from and d.id.serviceDate < :to
            group by d.id.itemId""")
    List<PeakReservation> findPeakReservations(Collection<String> itemIds, LocalDate from, LocalDate to);

    interface PeakReservation {
        String getItemId();

        Integer getReserved();
    }
}
