package travel.tripforge.hotels.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import travel.tripforge.hotels.holds.HoldService;

/**
 * Releases the holds of a cancelled booking. The event is matched on its {@code bookingId}
 * (the id the booking service passed when it placed the holds).
 */
@Component
public class BookingCancelledListener {

    public static final String TOPIC = "booking.cancelled";

    private static final Logger log = LoggerFactory.getLogger(BookingCancelledListener.class);

    private final HoldService holds;
    private final ObjectMapper mapper;

    public BookingCancelledListener(HoldService holds, ObjectMapper mapper) {
        this.holds = holds;
        this.mapper = mapper;
    }

    @KafkaListener(topics = TOPIC)
    public void onBookingCancelled(String payload) {
        String bookingId = bookingId(payload);
        if (bookingId == null) {
            log.warn("Ignoring {} event without a bookingId: {}", TOPIC, payload);
            return;
        }
        int released = holds.releaseBooking(bookingId);
        log.info("Booking {} cancelled: released {} holds", bookingId, released);
    }

    private String bookingId(String payload) {
        try {
            JsonNode event = mapper.readTree(payload);
            for (String field : new String[] {"bookingId", "id"}) {
                JsonNode value = event.path(field);
                if (value.isTextual() || value.isNumber()) {
                    return value.asText();
                }
            }
            return null;
        } catch (JsonProcessingException e) {
            log.warn("Ignoring unreadable {} event: {}", TOPIC, e.getOriginalMessage());
            return null;
        }
    }
}
