package travel.tripforge.hotels.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import travel.tripforge.hotels.catalog.Hotel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * A hotel as the API returns it. {@code fare} is the base rate per room per night in {@code currency};
 * {@code checkIn}, {@code checkOut}, {@code nights} and {@code roomsAvailable} are set when dates are given.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelItem(
        String id,
        String name,
        String city,
        int stars,
        String address,
        BigDecimal fare,
        String currency,
        LocalDate checkIn,
        LocalDate checkOut,
        Integer nights,
        Integer roomsAvailable) {

    static HotelItem of(Hotel h, LocalDate checkIn, LocalDate checkOut, Integer roomsAvailable) {
        Integer nights = checkIn == null ? null : (int) ChronoUnit.DAYS.between(checkIn, checkOut);
        return new HotelItem(h.id(), h.name(), h.city(), h.stars(), h.address(),
                BigDecimal.valueOf(h.fare()).setScale(2, RoundingMode.HALF_UP), h.currency(),
                checkIn, checkOut, nights, roomsAvailable);
    }
}
