--liquibase formatted sql

--changeset mateusz:005-seed-sample-flights
INSERT INTO flights (flight_number, origin, destination, departure_time, duration_minutes, trip_type, rows_count, seats_per_row)
VALUES
    ('LO381', 'WAW', 'MUC', '2026-12-20 08:30:00', 105, 'ROUND_TRIP', 20, 6),
    ('LO281', 'WAW', 'LHR', '2026-12-21 14:15:00', 165, 'ONE_WAY',    25, 6),
    ('LO335', 'WAW', 'CDG', '2026-12-22 10:00:00', 150, 'ROUND_TRIP', 18, 6);