package travel.tripforge.hotels.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.hotels.catalog.Hotel;
import travel.tripforge.hotels.catalog.HotelRepository;
import travel.tripforge.hotels.holds.HoldService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemsController.class)
class ItemsControllerTest {

    private static final LocalDate IN = LocalDate.of(2027, 3, 12);
    private static final LocalDate OUT = LocalDate.of(2027, 3, 19);
    private static final Hotel PARK = new Hotel("HT00002", "Park New York Inn", "NYC", 3, "1 Park Lane, New York", 20, 140.0, "USD");
    private static final Hotel GRAND = new Hotel("HT00012", "Grand New York Hotel", "NYC", 5, "9 High Street, New York", 30, 410.0, "USD");

    @Autowired
    MockMvc mvc;
    @MockBean
    HotelRepository hotels;
    @MockBean
    HoldService holds;

    @Test
    void returnsHotelsWithEnoughRoomsForTheWholeStay() throws Exception {
        when(hotels.findByCity("NYC", PageRequest.of(0, 50, Sort.by("fare")))).thenReturn(List.of(PARK, GRAND));
        when(holds.available(anyMap(), eq(IN), eq(OUT))).thenReturn(Map.of("HT00002", 0, "HT00012", 4));

        mvc.perform(get("/items").param("city", "nyc").param("checkIn", "2027-03-12").param("checkOut", "2027-03-19"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("HT00012"))
                .andExpect(jsonPath("$[0].fare").value(410.0))
                .andExpect(jsonPath("$[0].nights").value(7))
                .andExpect(jsonPath("$[0].roomsAvailable").value(4));
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() throws Exception {
        mvc.perform(get("/items").param("city", "NYC").param("checkIn", "2027-03-12").param("checkOut", "2027-03-12"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsStaysLongerThanThirtyNights() throws Exception {
        mvc.perform(get("/items").param("city", "NYC").param("checkIn", "2027-03-01").param("checkOut", "2027-04-15"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsOneHotelWithRoomsForAStay() throws Exception {
        when(hotels.findById("HT00012")).thenReturn(Optional.of(GRAND));
        when(holds.available(Map.of("HT00012", 30), IN, OUT)).thenReturn(Map.of("HT00012", 27));

        mvc.perform(get("/items/HT00012").param("checkIn", "2027-03-12").param("checkOut", "2027-03-19"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Grand New York Hotel"))
                .andExpect(jsonPath("$.roomsAvailable").value(27));
    }

    @Test
    void unknownHotelIsNotFound() throws Exception {
        when(hotels.findById("NOPE")).thenReturn(Optional.empty());

        mvc.perform(get("/items/NOPE")).andExpect(status().isNotFound());
    }
}
