package travel.tripforge.hotels.holds;

import java.util.OptionalInt;

/** How many units of a catalog item exist per day (from the catalog). */
public interface CapacityProvider {

    /** Empty when the item is not in the catalog. */
    OptionalInt capacityOf(String itemId);
}
