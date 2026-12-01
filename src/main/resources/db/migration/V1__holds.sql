CREATE TABLE holds (
    id          UUID PRIMARY KEY,
    booking_id  VARCHAR(64)              NOT NULL,
    item_id     VARCHAR(32)              NOT NULL,
    start_date  DATE                     NOT NULL,
    end_date    DATE                     NOT NULL,
    quantity    INTEGER                  NOT NULL,
    status      VARCHAR(16)              NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX holds_booking_idx ON holds (booking_id);
CREATE INDEX holds_status_expires_idx ON holds (status, expires_at);

-- Units reserved (held or confirmed) per item and day; the row lock serialises holds.
CREATE TABLE inventory_days (
    item_id      VARCHAR(32) NOT NULL,
    service_date DATE        NOT NULL,
    reserved     INTEGER     NOT NULL,
    PRIMARY KEY (item_id, service_date)
);
