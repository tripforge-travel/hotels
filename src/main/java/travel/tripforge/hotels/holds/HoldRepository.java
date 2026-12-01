package travel.tripforge.hotels.holds;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HoldRepository extends JpaRepository<Hold, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hold h where h.id = :id")
    Optional<Hold> findByIdForUpdate(UUID id);

    @Query("select h.id from Hold h where h.bookingId = :bookingId and h.status in :statuses")
    List<UUID> findIdsByBooking(String bookingId, Collection<HoldStatus> statuses);

    @Query("select h.id from Hold h where h.status = :status and h.expiresAt <= :now order by h.expiresAt")
    List<UUID> findExpiredIds(HoldStatus status, Instant now, Pageable page);
}
