package admin.backend.service;

import admin.backend.dto.FlightDto;
import admin.backend.exception.ResourceNotFoundException;
import admin.backend.model.Airport;
import admin.backend.model.Flight;
import admin.backend.model.ReservationStatus;
import admin.backend.model.TripType;
import admin.backend.repository.FlightRepository;
import admin.backend.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import admin.backend.exception.BusinessRuleException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;
import admin.backend.exception.ConflictException;

@ExtendWith(MockitoExtension.class)
class FlightServiceTest {

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private FlightService flightService;

    @Test
    void createFlight_shouldNormalizeFlightNumberAndSave() {

        FlightDto.Request request = new FlightDto.Request(
                "  lo381  ",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().plusDays(10),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        when(flightRepository.save(any(Flight.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FlightDto.Response response = flightService.createFlight(request);

        assertThat(response.flightNumber()).isEqualTo("LO381"); // Test Normalize Flight Number
        assertThat(response.origin().code()).isEqualTo("WAW");
        assertThat(response.destination().code()).isEqualTo("MUC");
        verify(flightRepository).save(any(Flight.class));
    }
    @Test
    void createFlight_shouldThrowBusinessRuleException_whenOriginEqualsDestination() {
        FlightDto.Request request = new FlightDto.Request(
                "LO100",
                Airport.WAW,
                Airport.WAW,
                LocalDateTime.now().plusDays(10),
                60,
                TripType.ONE_WAY,
                20,
                6
        );

        assertThatThrownBy(() -> flightService.createFlight(request))
                .isInstanceOf(BusinessRuleException.class);

        verify(flightRepository, never()).save(any());
    }

    @Test
    void createFlight_shouldThrowBusinessRuleException_whenDepartureTimeIsInThePast() {
        FlightDto.Request request = new FlightDto.Request(
                "LO100",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().minusDays(1),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        assertThatThrownBy(() -> flightService.createFlight(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("przeszłości");

        verify(flightRepository, never()).save(any());
    }


    @Test
    void updateFlight_shouldUpdateFieldsAndNormalizeFlightNumber() {

        Flight existingFlight = new Flight(
                "LO100",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().plusDays(10),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        LocalDateTime newDeparture = LocalDateTime.now().plusDays(10);
        FlightDto.Request updateRequest = new FlightDto.Request(
                "  lo777  ",
                Airport.KRK,
                Airport.FRA,
                newDeparture,
                110,
                TripType.ROUND_TRIP,
                30,
                4
        );

        when(flightRepository.findById(1L)).thenReturn(Optional.of(existingFlight));

        FlightDto.Response response = flightService.updateFlight(1L, updateRequest);

        assertThat(response.flightNumber()).isEqualTo("LO777");
        assertThat(response.origin().code()).isEqualTo("KRK");
        assertThat(response.destination().code()).isEqualTo("FRA");
        assertThat(response.departureTime()).isEqualTo(newDeparture);
        assertThat(response.durationMinutes()).isEqualTo(110);
        assertThat(response.tripType()).isEqualTo(TripType.ROUND_TRIP);
        assertThat(response.rowsCount()).isEqualTo(30);
        assertThat(response.seatsPerRow()).isEqualTo(4);
    }


    @Test
    void updateFlight_shouldThrowBusinessRuleException_whenOriginEqualsDestination() {
        FlightDto.Request invalidRequest = new FlightDto.Request(
                "LO777",
                Airport.WAW,
                Airport.WAW,
                LocalDateTime.now().plusDays(15),
                90,
                TripType.ONE_WAY,
                20,
                6
        );

        assertThatThrownBy(() -> flightService.updateFlight(1L, invalidRequest))
                .isInstanceOf(BusinessRuleException.class);

        verify(flightRepository, never()).findById(any());
    }


    @Test
    void deleteFlight_shouldDeleteFlight_whenNoReservationsExist() {
        Flight flight = new Flight(
                "LO100",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().plusDays(5),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.existsByFlightId(1L)).thenReturn(false);

        flightService.deleteFlight(1L);

        verify(flightRepository).delete(flight);
    }


    @Test
    void deleteFlight_shouldThrowConflictException_whenFlightHasReservations() {
        Flight flight = new Flight(
                "LO100",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().plusDays(5),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.existsByFlightId(1L)).thenReturn(true);

        assertThatThrownBy(() -> flightService.deleteFlight(1L))
                .isInstanceOf(ConflictException.class);

        verify(flightRepository, never()).delete(any());
    }


    @Test
    void getOccupiedSeats_shouldReturnConfirmedSeats_whenFlightExists() {
        Flight flight = new Flight(
                "LO100",
                Airport.WAW,
                Airport.MUC,
                LocalDateTime.now().plusDays(5),
                95,
                TripType.ONE_WAY,
                20,
                6
        );

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.findSeatNumbersByFlightIdAndStatus(1L, ReservationStatus.CONFIRMED))
                .thenReturn(List.of("1A", "2B"));

        List<String> occupiedSeats = flightService.getOccupiedSeats(1L);

        assertThat(occupiedSeats).containsExactly("1A", "2B");
        verify(reservationRepository).findSeatNumbersByFlightIdAndStatus(1L, ReservationStatus.CONFIRMED);
    }

    @Test
    void getOccupiedSeats_shouldThrowResourceNotFoundException_whenFlightDoesNotExist() {
        when(flightRepository.findById(705L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> flightService.getOccupiedSeats(705L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reservationRepository, never()).findSeatNumbersByFlightIdAndStatus(any(), any());
    }
}