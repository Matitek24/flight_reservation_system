package admin.backend.event;

import java.time.LocalDateTime;

public record ReservationCreatedEvent(
        String toEmail,
        String passengerName,
        String reservationNumber,
        String flightNumber,
        LocalDateTime departureTime,
        String seatNumber
) {}