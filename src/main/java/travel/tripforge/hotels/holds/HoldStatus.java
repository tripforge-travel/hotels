package travel.tripforge.hotels.holds;

public enum HoldStatus {
    /** Units are reserved until the hold expires or is confirmed. */
    HELD,
    /** The booking was confirmed; units stay reserved. */
    CONFIRMED,
    /** Released by the booking (DELETE or booking.cancelled); units are free again. */
    RELEASED,
    /** Not confirmed in time; units are free again. */
    EXPIRED
}
