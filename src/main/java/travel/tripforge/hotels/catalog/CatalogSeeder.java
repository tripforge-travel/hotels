package travel.tripforge.hotels.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.BulkOperationException;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/** Loads the test catalog on first start, when the hotels collection is empty. */
@Component
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final int BATCH = 1000;

    private final MongoTemplate mongo;
    private final SeedProperties properties;

    public CatalogSeeder(MongoTemplate mongo, SeedProperties properties) {
        this.mongo = mongo;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        long existing = mongo.estimatedCount(Hotel.class);
        if (existing > 0) {
            log.info("Hotel catalog has {} hotels; not seeding", existing);
            return;
        }
        List<Hotel> hotels = HotelCatalogGenerator.generate(properties);
        log.info("Seeding hotel catalog: {} hotels in {} cities", hotels.size(), properties.cities());
        for (int i = 0; i < hotels.size(); i += BATCH) {
            List<Hotel> batch = hotels.subList(i, Math.min(hotels.size(), i + BATCH));
            try {
                mongo.bulkOps(BulkOperations.BulkMode.UNORDERED, Hotel.class).insert(batch).execute();
            } catch (BulkOperationException | DuplicateKeyException e) {
                // Another replica is seeding at the same time; ids are deterministic, so duplicates are harmless.
                log.info("Some hotels already existed while seeding ({})", e.getClass().getSimpleName());
            }
        }
    }
}
