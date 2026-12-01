package travel.tripforge.hotels.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A hotel and the rooms TripForge can sell in it each night.
 *
 * @param rooms rooms per night
 * @param fare  base rate per room per night, in {@code currency} (the city's currency)
 */
@Document("hotels")
@CompoundIndex(name = "city_fare", def = "{'city': 1, 'fare': 1}")
public record Hotel(
        @Id String id,
        String name,
        String city,
        int stars,
        String address,
        int rooms,
        double fare,
        String currency) {
}
