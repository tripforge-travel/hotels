package travel.tripforge.hotels.holds;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A hold on {@code quantity} units of one catalog item for the days {@code [startDate, endDate)}.
 */
@Entity
@Table(name = "holds")
public class Hold {

    @Id
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private String bookingId;

    @Column(name = "item_id", nullable = false)
    private String itemId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HoldStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected Hold() {
    }

    public Hold(String bookingId, String itemId, LocalDate startDate, LocalDate endDate, int quantity,
                Instant now, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.bookingId = bookingId;
        this.itemId = itemId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.quantity = quantity;
        this.status = HoldStatus.HELD;
        this.createdAt = now;
        this.updatedAt = now;
        this.expiresAt = expiresAt;
    }

    public void moveTo(HoldStatus next, Instant now) {
        this.status = next;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == HoldStatus.HELD || status == HoldStatus.CONFIRMED;
    }

    public boolean isExpired(Instant now) {
        return status == HoldStatus.HELD && !expiresAt.isAfter(now);
    }

    public UUID getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getItemId() {
        return itemId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public int getQuantity() {
        return quantity;
    }

    public HoldStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
