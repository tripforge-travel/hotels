package travel.tripforge.hotels.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Generates a deterministic test catalog: hotels spread round-robin over the first N cities. */
public final class HotelCatalogGenerator {

    private static final String[] BRANDS = {"Grand", "Harbour", "Park", "Central", "Riverside", "Royal", "City", "Garden"};
    private static final String[] KINDS = {"Hotel", "Suites", "Inn", "Residences", "Lodge"};
    private static final String[] STREETS = {"High Street", "Market Square", "Station Road", "Main Avenue", "Park Lane"};

    private HotelCatalogGenerator() {
    }

    public static List<Hotel> generate(SeedProperties p) {
        Random random = new Random(p.randomSeed());
        int cityCount = Math.max(1, Math.min(p.cities(), Cities.ALL.size()));
        List<Hotel> hotels = new ArrayList<>(p.hotels());
        for (int i = 0; i < p.hotels(); i++) {
            Cities.City city = Cities.ALL.get(i % cityCount);
            int stars = 2 + random.nextInt(4);
            double rateUsd = 40 + stars * 35 * (0.7 + random.nextDouble() * 0.8);
            hotels.add(new Hotel(
                    "HT%05d".formatted(i + 1),
                    "%s %s %s".formatted(BRANDS[random.nextInt(BRANDS.length)], city.name(), KINDS[random.nextInt(KINDS.length)]),
                    city.code(),
                    stars,
                    "%d %s, %s".formatted(1 + random.nextInt(300), STREETS[random.nextInt(STREETS.length)], city.name()),
                    10 + random.nextInt(51),
                    Cities.localAmount(rateUsd, city.currency()),
                    city.currency()));
        }
        return hotels;
    }
}
