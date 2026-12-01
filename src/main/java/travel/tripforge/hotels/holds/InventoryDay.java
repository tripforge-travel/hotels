package travel.tripforge.hotels.holds;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/**
 * How many units of one catalog item are reserved (held or confirmed) on one day.
 * The row is the lock that serialises holds on the same item and day.
 */
@Entity
@Table(name = "inventory_days")
public class InventoryDay {

    @EmbeddedId
    private Key id;

    @Column(nullable = false)
    private int reserved;

    protected InventoryDay() {
    }

    public InventoryDay(String itemId, LocalDate serviceDate) {
        this.id = new Key(itemId, serviceDate);
        this.reserved = 0;
    }

    public Key getId() {
        return id;
    }

    public int getReserved() {
        return reserved;
    }

    public void reserve(int quantity) {
        this.reserved += quantity;
    }

    public void free(int quantity) {
        this.reserved = Math.max(0, this.reserved - quantity);
    }

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "item_id", nullable = false)
        private String itemId;

        @Column(name = "service_date", nullable = false)
        private LocalDate serviceDate;

        protected Key() {
        }

        public Key(String itemId, LocalDate serviceDate) {
            this.itemId = itemId;
            this.serviceDate = serviceDate;
        }

        public String getItemId() {
            return itemId;
        }

        public LocalDate getServiceDate() {
            return serviceDate;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && itemId.equals(k.itemId) && serviceDate.equals(k.serviceDate);
        }

        @Override
        public int hashCode() {
            return Objects.hash(itemId, serviceDate);
        }
    }
}
