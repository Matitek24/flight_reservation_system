package admin.backend.dto;

import admin.backend.model.ReservationStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public final class ReservationDto {

    private ReservationDto() {
    }

    public record CreateRequest(
            @NotNull(message = "ID lotu jest wymagane")
            Long flightId,

            @NotBlank(message = "Numer miejsca jest wymagany")
            @Pattern(regexp = "^[1-9][0-9]?[A-I]$", message = "Niepoprawny format miejsca (np. 12A)")
            String seatNumber,

            @NotBlank(message = "Imię pasazera jest wymagane")
            @Size(max = 100)
            String firstName,

            @NotBlank(message = "Nazwisko pasazera jest wymagane")
            @Size(max = 100)
            String lastName,

            @NotBlank(message = "Email pasazera jest wymagany")
            @Email(message = "Niepoprawny format adresu email")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Numer telefonu jest wymagany")
            @Pattern(
                    regexp = "^\\+?[0-9][0-9\\s-]{7,18}[0-9]$",
                    message = "Niepoprawny format numeru telefonu (np. +48 123 456 789)"
            )
            String phoneNumber
    ) {}

    public record UpdateSeatRequest(
            @NotBlank(message = "Numer miejsca jest wymagany")
            @Pattern(regexp = "^[1-9][0-9]?[A-Ia-i]$", message = "Niepoprawny format miejsca (np. 12A)")
            String seatNumber
    ) {}

    public record Response(
            Long id,
            String reservationNumber,
            Long flightId,
            String flightNumber,
            String origin,
            String destination,
            LocalDateTime departureTime,
            String seatNumber,
            ReservationStatus status,
            Long passengerId,
            String passengerFullName,
            String passengerEmail,
            String passengerPhone,
            boolean departed,
            LocalDateTime createdAt
    ) {}
}