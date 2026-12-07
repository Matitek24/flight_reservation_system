package admin.backend.service;

import admin.backend.dto.ReservationDto;
import admin.backend.event.ReservationCreatedEvent;
import admin.backend.exception.BusinessRuleException;
import admin.backend.exception.ConflictException;
import admin.backend.exception.ResourceNotFoundException;
import admin.backend.model.*;
import admin.backend.repository.FlightRepository;
import admin.backend.repository.PassengerRepository;
import admin.backend.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ReservationService reservationService;


    @Test
    void createReservation_shouldCreateReservation_whenPassengerAlreadyExists() {
        Flight flight = futureFlight();
        Passenger passenger = samplePassenger();
        ReservationDto.CreateRequest request = createRequest("3A");

        when(flightRepository.findById(1L)).thenReturn(Optional.of(flight));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                1L, "3A", ReservationStatus.CONFIRMED)).thenReturn(false);
        when(passengerRepository.findByEmail("jan@example.com")).thenReturn(Optional.of(passenger));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReservationDto.Response response = reservationService.createReservation(request);

        assertThat(response.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(response.seatNumber()).isEqualTo("3A");
        assertThat(response.reservationNumber()).startsWith("RES-");

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        assertThat(captor.getValue().getPassenger()).isEqualTo(passenger);
        verify(passengerRepository, never()).save(any());

        verify(eventPublisher).publishEvent(any(ReservationCreatedEvent.class));
    }

    @Test
    void createReservation_shouldThrowResourceNotFoundException_whenFlightDoesNotExist() {
        when(flightRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.createReservation(createRequest("3A")))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createReservation_shouldThrowBusinessRuleException_whenFlightAlreadyDeparted() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(pastFlight()));

        assertThatThrownBy(() -> reservationService.createReservation(createRequest("3A")))
                .isInstanceOf(BusinessRuleException.class);

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createReservation_shouldThrowConflictException_whenSeatAlreadyTaken() {
        when(flightRepository.findById(1L)).thenReturn(Optional.of(futureFlight()));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                1L, "3A", ReservationStatus.CONFIRMED)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation(createRequest("3A")))
                .isInstanceOf(ConflictException.class);

        verify(reservationRepository, never()).save(any());
        verify(passengerRepository, never()).save(any());
    }

    // ---------- updateSeat ----------

    @Test
    void updateSeat_shouldUpdateSeat_whenSeatIsFree() {
        Reservation reservation = sampleReservation(futureFlight(), "3A", ReservationStatus.CONFIRMED);

        when(reservationRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                1L, "4B", ReservationStatus.CONFIRMED)).thenReturn(false);

        ReservationDto.Response response =
                reservationService.updateSeat(10L, new ReservationDto.UpdateSeatRequest("4B"));

        assertThat(response.seatNumber()).isEqualTo("4B");
        assertThat(reservation.getSeatNumber()).isEqualTo("4B");
    }

    @Test
    void updateSeat_shouldThrowConflictException_whenNewSeatTaken() {
        Reservation reservation = sampleReservation(futureFlight(), "3A", ReservationStatus.CONFIRMED);

        when(reservationRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                1L, "4B", ReservationStatus.CONFIRMED)).thenReturn(true);

        assertThatThrownBy(() ->
                reservationService.updateSeat(10L, new ReservationDto.UpdateSeatRequest("4B")))
                .isInstanceOf(ConflictException.class);

        assertThat(reservation.getSeatNumber()).isEqualTo("3A");
    }

    // ---------- cancelReservation ----------

    @Test
    void cancelReservation_shouldSetStatusCancelled_whenReservationConfirmed() {
        Reservation reservation = sampleReservation(futureFlight(), "3A", ReservationStatus.CONFIRMED);
        when(reservationRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(reservation));

        ReservationDto.Response response = reservationService.cancelReservation(10L);

        assertThat(response.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
    }

    // ---------- getters ----------

    @Test
    void getReservationById_shouldThrowResourceNotFoundException_whenNotFound() {
        when(reservationRepository.findByIdWithDetails(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.getReservationById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getReservationsByPassengerEmail_shouldThrowResourceNotFoundException_whenPassengerMissing() {
        when(passengerRepository.findByEmail("jan@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.getReservationsByPassengerEmail("jan@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reservationRepository, never()).findAllByPassengerEmail(any());
    }

    @Test
    void deleteReservation_shouldDelete_whenReservationExists() {
        Reservation reservation = sampleReservation(futureFlight(), "3A", ReservationStatus.CONFIRMED);
        when(reservationRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(reservation));

        reservationService.deleteReservation(10L);

        verify(reservationRepository).delete(reservation);
    }

    @Test
    void deleteReservation_shouldThrowResourceNotFoundException_whenReservationMissing() {
        when(reservationRepository.findByIdWithDetails(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.deleteReservation(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reservationRepository, never()).delete(any());
    }

    // ---------- helpers ----------

    private Flight futureFlight() {
        return Flight.builder()
                .id(1L)
                .flightNumber("LO123")
                .origin(Airport.WAW)
                .destination(Airport.MUC)
                .departureTime(LocalDateTime.now().plusDays(5))
                .rowsCount(10)
                .seatsPerRow(6)
                .build();
    }

    private Flight pastFlight() {
        Flight flight = futureFlight();
        flight.setDepartureTime(LocalDateTime.now().minusDays(1));
        return flight;
    }

    private Passenger samplePassenger() {
        return Passenger.builder()
                .id(5L)
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .phoneNumber("+48111111111")
                .build();
    }

    private Reservation sampleReservation(Flight flight, String seat, ReservationStatus status) {
        return Reservation.builder()
                .id(10L)
                .reservationNumber("RES-ABC12345")
                .flight(flight)
                .passenger(samplePassenger())
                .seatNumber(seat)
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private ReservationDto.CreateRequest createRequest(String seat) {
        return new ReservationDto.CreateRequest(
                1L, seat, "Jan", "Kowalski", "jan@example.com", "+48111111111"
        );
    }
}