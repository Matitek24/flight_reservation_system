--liquibase formatted sql

--changeset mateusz:001-create-flights-table
CREATE TABLE flights (
                         id               BIGSERIAL    PRIMARY KEY,
                         flight_number    VARCHAR(20)  NOT NULL,
                         origin           VARCHAR(100) NOT NULL,
                         destination      VARCHAR(100) NOT NULL,
                         departure_time   TIMESTAMP    NOT NULL,
                         duration_minutes INTEGER      NOT NULL,
                         trip_type        VARCHAR(20)  NOT NULL,
                         rows_count       INTEGER      NOT NULL,
                         seats_per_row    INTEGER      NOT NULL
);

--changeset mateusz:002-create-passengers-table
CREATE TABLE passengers (
                            id           BIGSERIAL    PRIMARY KEY,
                            first_name   VARCHAR(100) NOT NULL,
                            last_name    VARCHAR(100) NOT NULL,
                            email        VARCHAR(255) NOT NULL UNIQUE,
                            phone_number VARCHAR(30)  NOT NULL
);

--changeset mateusz:003-create-reservations-table
CREATE TABLE reservations (
                              id                 BIGSERIAL   PRIMARY KEY,
                              reservation_number VARCHAR(20) NOT NULL UNIQUE,
                              flight_id          BIGINT      NOT NULL REFERENCES flights(id),
                              passenger_id       BIGINT      NOT NULL REFERENCES passengers(id),
                              seat_number        VARCHAR(10) NOT NULL,
                              status             VARCHAR(20) NOT NULL,
                              created_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--changeset mateusz:004-create-partial-unique-index-active-seat
CREATE UNIQUE INDEX uq_flight_active_seat
    ON reservations (flight_id, seat_number)
    WHERE status = 'CONFIRMED';