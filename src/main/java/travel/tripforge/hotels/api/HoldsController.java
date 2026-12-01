package travel.tripforge.hotels.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.hotels.holds.Hold;
import travel.tripforge.hotels.holds.HoldService;
import travel.tripforge.hotels.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/holds")
public class HoldsController {

    private final HoldService holds;

    public HoldsController(HoldService holds) {
        this.holds = holds;
    }

    public record HoldRequest(
            @NotBlank String bookingId,
            @NotBlank String itemId,
            @NotNull LocalDate checkIn,
            @NotNull LocalDate checkOut,
            @Min(1) @Max(9) int rooms) {
    }

    public record HotelHold(UUID id, String bookingId, String itemId, LocalDate checkIn, LocalDate checkOut,
                            int rooms, HoldStatus status, Instant expiresAt) {
        static HotelHold of(Hold h) {
            return new HotelHold(h.getId(), h.getBookingId(), h.getItemId(), h.getStartDate(), h.getEndDate(),
                    h.getQuantity(), h.getStatus(), h.getExpiresAt());
        }
    }

    /** Holds rooms in a hotel for every night of the stay until confirmed, released or expired. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HotelHold place(@Valid @RequestBody HoldRequest request) {
        ItemsController.checkStay(request.checkIn(), request.checkOut());
        return HotelHold.of(holds.place(request.bookingId(), request.itemId(), request.checkIn(),
                request.checkOut(), request.rooms()));
    }

    @PostMapping("/{id}/confirm")
    public HotelHold confirm(@PathVariable UUID id) {
        return HotelHold.of(holds.confirm(id));
    }

    @DeleteMapping("/{id}")
    public HotelHold release(@PathVariable UUID id) {
        return HotelHold.of(holds.release(id));
    }
}
