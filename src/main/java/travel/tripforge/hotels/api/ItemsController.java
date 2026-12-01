package travel.tripforge.hotels.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.hotels.catalog.Hotel;
import travel.tripforge.hotels.catalog.HotelRepository;
import travel.tripforge.hotels.holds.HoldExceptions;
import travel.tripforge.hotels.holds.HoldService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/items")
public class ItemsController {

    static final int MAX_NIGHTS = 30;

    private final HotelRepository hotels;
    private final HoldService holds;

    public ItemsController(HotelRepository hotels, HoldService holds) {
        this.hotels = hotels;
        this.holds = holds;
    }

    /** Hotels in a city with at least {@code rooms} rooms free on every night of the stay, cheapest first. */
    @GetMapping
    public List<HotelItem> search(
            @RequestParam @Pattern(regexp = "[A-Za-z]{3}") String city,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") @Min(1) @Max(9) int rooms,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        checkStay(checkIn, checkOut);
        List<Hotel> found = hotels.findByCity(city.toUpperCase(Locale.ROOT), PageRequest.of(0, limit, Sort.by("fare")));
        Map<String, Integer> free = holds.available(
                found.stream().collect(Collectors.toMap(Hotel::id, Hotel::rooms)), checkIn, checkOut);
        return found.stream()
                .filter(h -> free.get(h.id()) >= rooms)
                .map(h -> HotelItem.of(h, checkIn, checkOut, free.get(h.id())))
                .toList();
    }

    /** One hotel; with {@code checkIn} and {@code checkOut}, also its rooms free for that stay. */
    @GetMapping("/{id}")
    public HotelItem get(@PathVariable String id,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        Hotel hotel = hotels.findById(id).orElseThrow(() -> new HoldExceptions.ItemNotFound(id));
        if (checkIn == null || checkOut == null) {
            return HotelItem.of(hotel, null, null, null);
        }
        checkStay(checkIn, checkOut);
        Integer free = holds.available(Map.of(hotel.id(), hotel.rooms()), checkIn, checkOut).get(hotel.id());
        return HotelItem.of(hotel, checkIn, checkOut, free);
    }

    static void checkStay(LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights < 1 || nights > MAX_NIGHTS) {
            throw new IllegalArgumentException("checkOut must be 1 to " + MAX_NIGHTS + " nights after checkIn");
        }
    }
}
