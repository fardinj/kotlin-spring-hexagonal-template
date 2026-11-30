CREATE TABLE orders (
    id           UUID PRIMARY KEY,
    customer_id  VARCHAR(100)   NOT NULL,
    status       VARCHAR(30)    NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    total_amount NUMERIC(19, 2) NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL,
    version      BIGINT         NOT NULL DEFAULT 0
);

CREATE TABLE order_lines (
    id         UUID PRIMARY KEY,
    order_id   UUID           NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id VARCHAR(100)   NOT NULL,
    quantity   INTEGER        NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    currency   VARCHAR(3)     NOT NULL
);

CREATE INDEX idx_order_lines_order_id ON order_lines (order_id);

CREATE TABLE outbox_messages (
    id             UUID PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id   VARCHAR(100) NOT NULL,
    event_type     VARCHAR(150) NOT NULL,
    topic          VARCHAR(150) NOT NULL,
    payload        TEXT         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    published_at   TIMESTAMPTZ
);

CREATE INDEX idx_outbox_pending ON outbox_messages (status, created_at)
    WHERE status = 'PENDING';
