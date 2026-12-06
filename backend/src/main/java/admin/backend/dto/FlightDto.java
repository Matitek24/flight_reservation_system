package admin.backend.dto;

import admin.backend.model.TripType;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class FlightDto {

    private FlightDto() {
    }

    public record Request(
            @NotBlank(message = "Numer lotu jest wymagany")
            @Size(max = 20)
            String flightNumber,

            @NotBlank(message = "Miejsce wylotu jest wymagane")
            @Size(max = 100)
            String origin,

            @NotBlank(message = "Miejsce przylotu jest wymagane")
            @Size(max = 100)
            String destination,

            @NotNull(message = "Data wylotu jest wymagana")
            LocalDateTime departureTime,

            @NotNull(message = "Czas trwania lotu jest wymagany")
            @Positive(message = "Czas trwania musi być większy od zera")
            Integer durationMinutes,

            @NotNull(message = "Typ lotu jest wymagany")
            TripType tripType,

            @NotNull
            @Min(value = 1, message = "Liczba rzędów musi wynosić minimum 1")
            @Max(value = 100, message = "Maksymalnie 100 rzędów")
            Integer rowsCount,

            @NotNull
            @Min(value = 1, message = "Minimum 1 miejsce w rzędzie")
            @Max(value = 9, message = "Maksymalnie 9 miejsc w rzędzie")
            Integer seatsPerRow
    ) {}

    public record Response(
            Long id,
            String flightNumber,
            String origin,
            String destination,
            LocalDateTime departureTime,
            Integer durationMinutes,
            TripType tripType,
            Integer rowsCount,
            Integer seatsPerRow,
            List<String> occupiedSeats
    ) {}
}