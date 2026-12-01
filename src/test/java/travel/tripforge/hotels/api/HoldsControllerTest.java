package travel.tripforge.hotels.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.hotels.holds.Hold;
import travel.tripforge.hotels.holds.HoldExceptions;
import travel.tripforge.hotels.holds.HoldService;
import travel.tripforge.hotels.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HoldsController.class)
class HoldsControllerTest {

    private static final LocalDate IN = LocalDate.of(2027, 3, 12);
    private static final LocalDate OUT = LocalDate.of(2027, 3, 19);
    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");
    private static final String BODY =
            "{\"bookingId\":\"b-1\",\"itemId\":\"HT00012\",\"checkIn\":\"2027-03-12\",\"checkOut\":\"2027-03-19\",\"rooms\":1}";

    @Autowired
    MockMvc mvc;
    @MockBean
    HoldService holds;

    private Hold hold() {
        return new Hold("b-1", "HT00012", IN, OUT, 1, NOW, NOW.plusSeconds(900));
    }

    @Test
    void placesAHoldForTheStay() throws Exception {
        when(holds.place("b-1", "HT00012", IN, OUT, 1)).thenReturn(hold());

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.checkIn").value("2027-03-12"))
                .andExpect(jsonPath("$.checkOut").value("2027-03-19"))
                .andExpect(jsonPath("$.rooms").value(1));
    }

    @Test
    void noRoomsLeftIsAConflict() throws Exception {
        when(holds.place(anyString(), anyString(), any(), any(), anyInt()))
                .thenThrow(new HoldExceptions.NotAvailable("HT00012", IN, 0, 1));

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsAStayWithoutNights() throws Exception {
        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("2027-03-19", "2027-03-12")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(holds);
    }

    @Test
    void confirmsAndReleases() throws Exception {
        Hold confirmed = hold();
        confirmed.moveTo(HoldStatus.CONFIRMED, NOW);
        when(holds.confirm(confirmed.getId())).thenReturn(confirmed);
        Hold released = hold();
        released.moveTo(HoldStatus.RELEASED, NOW);
        when(holds.release(released.getId())).thenReturn(released);

        mvc.perform(post("/holds/{id}/confirm", confirmed.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(delete("/holds/{id}", released.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RELEASED"));
    }

    @Test
    void expiredHoldCannotBeConfirmed() throws Exception {
        Hold hold = hold();
        when(holds.confirm(hold.getId())).thenThrow(new HoldExceptions.HoldConflict("expired"));

        mvc.perform(post("/holds/{id}/confirm", hold.getId())).andExpect(status().isConflict());
    }
}
