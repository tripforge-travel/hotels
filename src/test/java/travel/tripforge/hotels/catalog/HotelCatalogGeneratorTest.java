package travel.tripforge.hotels.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class HotelCatalogGeneratorTest {

    @Test
    void spreadsTheConfiguredHotelsEvenlyOverTheCities() {
        List<Hotel> hotels = HotelCatalogGenerator.generate(new SeedProperties(true, 50, 5000, 42));

        assertThat(hotels).hasSize(5000);
        assertThat(hotels).extracting(Hotel::id).doesNotHaveDuplicates();
        Map<String, Long> perCity = hotels.stream().collect(Collectors.groupingBy(Hotel::city, Collectors.counting()));
        assertThat(perCity).hasSize(50).containsEntry("NYC", 100L).containsEntry("LON", 100L);
        assertThat(hotels).allSatisfy(h -> {
            assertThat(h.stars()).isBetween(2, 5);
            assertThat(h.rooms()).isBetween(10, 60);
            assertThat(h.fare()).isPositive();
        });
    }

    @Test
    void ratesAreInTheCityCurrency() {
        List<Hotel> hotels = HotelCatalogGenerator.generate(new SeedProperties(true, 3, 30, 42));

        assertThat(hotels).filteredOn(h -> h.city().equals("PAR")).allMatch(h -> h.currency().equals("EUR"));
        assertThat(hotels).filteredOn(h -> h.city().equals("NYC")).allMatch(h -> h.currency().equals("USD"));
    }

    @Test
    void isDeterministic() {
        SeedProperties p = new SeedProperties(true, 10, 200, 7);

        assertThat(HotelCatalogGenerator.generate(p)).isEqualTo(HotelCatalogGenerator.generate(p));
    }
}
