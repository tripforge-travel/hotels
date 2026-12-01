package travel.tripforge.hotels.holds;

import java.util.UUID;

public final class HoldExceptions {

    private HoldExceptions() {
    }

    public static class ItemNotFound extends RuntimeException {
        public ItemNotFound(String itemId) {
            super("Item " + itemId + " not found");
        }
    }

    public static class HoldNotFound extends RuntimeException {
        public HoldNotFound(UUID id) {
            super("Hold " + id + " not found");
        }
    }

    /** Not enough units left on at least one day of the hold. */
    public static class NotAvailable extends RuntimeException {
        public NotAvailable(String itemId, Object day, int available, int requested) {
            super("Item " + itemId + " has " + available + " left on " + day + ", " + requested + " requested");
        }
    }

    /** The hold is in a state that does not allow the operation (expired, released). */
    public static class HoldConflict extends RuntimeException {
        public HoldConflict(String message) {
            super(message);
        }
    }
}
