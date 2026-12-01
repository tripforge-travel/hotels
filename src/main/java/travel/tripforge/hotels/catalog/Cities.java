package travel.tripforge.hotels.catalog;

import java.util.List;
import java.util.Map;

/** The cities the test catalog is generated for, with the local currency fares are set in. */
public final class Cities {

    public record City(String code, String name, String currency) {
    }

    public static final List<City> ALL = List.of(
            new City("LON", "London", "GBP"), new City("NYC", "New York", "USD"),
            new City("PAR", "Paris", "EUR"), new City("TYO", "Tokyo", "JPY"),
            new City("SYD", "Sydney", "AUD"), new City("YTO", "Toronto", "CAD"),
            new City("BER", "Berlin", "EUR"), new City("MAD", "Madrid", "EUR"),
            new City("ROM", "Rome", "EUR"), new City("AMS", "Amsterdam", "EUR"),
            new City("DXB", "Dubai", "AED"), new City("SIN", "Singapore", "SGD"),
            new City("HKG", "Hong Kong", "HKD"), new City("BKK", "Bangkok", "THB"),
            new City("DEL", "Delhi", "INR"), new City("BOM", "Mumbai", "INR"),
            new City("SFO", "San Francisco", "USD"), new City("LAX", "Los Angeles", "USD"),
            new City("CHI", "Chicago", "USD"), new City("MIA", "Miami", "USD"),
            new City("MEX", "Mexico City", "MXN"), new City("SAO", "Sao Paulo", "BRL"),
            new City("ZRH", "Zurich", "CHF"), new City("VIE", "Vienna", "EUR"),
            new City("CPH", "Copenhagen", "DKK"), new City("STO", "Stockholm", "SEK"),
            new City("OSL", "Oslo", "NOK"), new City("DUB", "Dublin", "EUR"),
            new City("LIS", "Lisbon", "EUR"), new City("ATH", "Athens", "EUR"),
            new City("IST", "Istanbul", "TRY"), new City("CAI", "Cairo", "EGP"),
            new City("JNB", "Johannesburg", "ZAR"), new City("SEL", "Seoul", "KRW"),
            new City("BJS", "Beijing", "CNY"), new City("SHA", "Shanghai", "CNY"),
            new City("KUL", "Kuala Lumpur", "MYR"), new City("MNL", "Manila", "PHP"),
            new City("AKL", "Auckland", "NZD"), new City("YVR", "Vancouver", "CAD"),
            new City("BOS", "Boston", "USD"), new City("SEA", "Seattle", "USD"),
            new City("WAS", "Washington", "USD"), new City("PRG", "Prague", "CZK"),
            new City("WAW", "Warsaw", "PLN"), new City("BUD", "Budapest", "HUF"),
            new City("EDI", "Edinburgh", "GBP"), new City("MAN", "Manchester", "GBP"),
            new City("BCN", "Barcelona", "EUR"), new City("MIL", "Milan", "EUR"));

    /** Rough units of each currency per US dollar, so generated local fares are plausible. */
    static final Map<String, Double> PER_USD = Map.ofEntries(
            Map.entry("USD", 1.0), Map.entry("GBP", 0.79), Map.entry("EUR", 0.92), Map.entry("JPY", 150.0),
            Map.entry("AUD", 1.52), Map.entry("CAD", 1.36), Map.entry("AED", 3.67), Map.entry("SGD", 1.34),
            Map.entry("HKD", 7.8), Map.entry("THB", 35.5), Map.entry("INR", 83.0), Map.entry("MXN", 17.0),
            Map.entry("BRL", 5.0), Map.entry("CHF", 0.88), Map.entry("DKK", 6.9), Map.entry("SEK", 10.4),
            Map.entry("NOK", 10.6), Map.entry("TRY", 32.0), Map.entry("EGP", 47.0), Map.entry("ZAR", 18.6),
            Map.entry("KRW", 1330.0), Map.entry("CNY", 7.2), Map.entry("MYR", 4.7), Map.entry("PHP", 56.0),
            Map.entry("NZD", 1.64), Map.entry("CZK", 23.0), Map.entry("PLN", 4.0), Map.entry("HUF", 360.0));

    private Cities() {
    }

    static double localAmount(double usd, String currency) {
        return Math.round(usd * PER_USD.getOrDefault(currency, 1.0) * 100.0) / 100.0;
    }
}
