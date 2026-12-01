package travel.tripforge.hotels.catalog;

import org.springframework.stereotype.Component;
import travel.tripforge.hotels.holds.CapacityProvider;

import java.util.OptionalInt;

@Component
public class HotelCapacity implements CapacityProvider {

    private final HotelRepository hotels;

    public HotelCapacity(HotelRepository hotels) {
        this.hotels = hotels;
    }

    @Override
    public OptionalInt capacityOf(String itemId) {
        return hotels.findById(itemId).map(h -> OptionalInt.of(h.rooms())).orElse(OptionalInt.empty());
    }
}
