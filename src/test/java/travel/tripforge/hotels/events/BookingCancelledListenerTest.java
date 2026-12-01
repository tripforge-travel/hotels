package travel.tripforge.hotels.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import travel.tripforge.hotels.holds.HoldService;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class BookingCancelledListenerTest {

    private final HoldService holds = mock(HoldService.class);
    private final BookingCancelledListener listener = new BookingCancelledListener(holds, new ObjectMapper());

    @Test
    void releasesTheHoldsOfTheCancelledBooking() {
        listener.onBookingCancelled("{\"bookingId\":\"b-42\",\"reason\":\"payment declined\"}");

        verify(holds).releaseBooking("b-42");
    }

    @Test
    void acceptsAnEventThatCallsTheBookingId() {
        listener.onBookingCancelled("{\"id\":\"b-43\"}");

        verify(holds).releaseBooking("b-43");
    }

    @Test
    void ignoresEventsWithoutABookingIdOrThatAreNotJson() {
        listener.onBookingCancelled("{\"status\":\"cancelled\"}");
        listener.onBookingCancelled("not json");

        verify(holds, never()).releaseBooking(anyString());
    }
}
