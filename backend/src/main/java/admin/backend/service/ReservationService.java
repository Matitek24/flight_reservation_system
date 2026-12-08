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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ReservationService(ReservationRepository reservationRepository, FlightRepository flightRepository, PassengerRepository passengerRepository, ApplicationEventPublisher eventPublisher) {
        this.reservationRepository = reservationRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<ReservationDto.Response> getAllReservations() {
        return reservationRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public ReservationDto.Response getReservationById(Long id) {
        return toResponse(findReservationOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<ReservationDto.Response> getReservationsByPassengerEmail(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        passengerRepository.findByEmail(normalizedEmail).orElseThrow(() -> new ResourceNotFoundException("Nie ma osoby o takim mailu w bazie danych"));

        return reservationRepository.findAllByPassengerEmail(normalizedEmail).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto.Response getReservationByNumber(String reservationNumber) {
        String normalized = reservationNumber.trim().toUpperCase();
        Reservation reservation = reservationRepository.findByReservationNumber(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono rezerwacji o numerze: " + normalized));
        return toResponse(reservation);
    }

    @Transactional
    public ReservationDto.Response createReservation(ReservationDto.CreateRequest request) {
        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono lotu o ID: " + request.flightId()));

        checkFlightNotDeparted(flight);

        SeatNumber seat = SeatNumber.parse(request.seatNumber());
        seat.validateForFlight(flight.getRowsCount(), flight.getSeatsPerRow());

        if (reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                flight.getId(), seat.value(), ReservationStatus.CONFIRMED)) {
            throw new ConflictException("Miejsce " + seat.value() + " w tym locie jest już zajęte");
        }

        Passenger passenger = findOrCreatePassenger(request);

        Reservation reservation = Reservation.builder()
                .reservationNumber(generateReservationNumber())
                .flight(flight)
                .passenger(passenger)
                .seatNumber(seat.value())
                .status(ReservationStatus.CONFIRMED)
                .createdAt(LocalDateTime.now())
                .build();


        Reservation saved = reservationRepository.save(reservation);

        eventPublisher.publishEvent(new ReservationCreatedEvent(
                passenger.getEmail(),
                passenger.getFirstName(),
                saved.getReservationNumber(),
                flight.getFlightNumber(),
                flight.getDepartureTime(),
                saved.getSeatNumber()
        ));

        return toResponse(saved);
    }

    @Transactional
    public ReservationDto.Response updateSeat(Long id, ReservationDto.UpdateSeatRequest request) {
        Reservation reservation = findReservationOrThrow(id);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new BusinessRuleException("Nie można zmienić miejsca w anulowanej rezerwacji");
        }

        Flight flight = reservation.getFlight();
        checkFlightNotDeparted(flight);

        SeatNumber newSeat = SeatNumber.parse(request.seatNumber());
        newSeat.validateForFlight(flight.getRowsCount(), flight.getSeatsPerRow());

        if (reservation.getSeatNumber().equals(newSeat.value())) {
            return toResponse(reservation);
        }

        if (reservationRepository.existsByFlightIdAndSeatNumberAndStatus(
                flight.getId(), newSeat.value(), ReservationStatus.CONFIRMED)) {
            throw new ConflictException("Miejsce " + newSeat.value() + " w tym locie jest już zajęte");
        }

        reservation.setSeatNumber(newSeat.value());
        return toResponse(reservation);
    }

    @Transactional
    public ReservationDto.Response cancelReservation(Long id) {
        Reservation reservation = findReservationOrThrow(id);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new BusinessRuleException("Rezerwacja jest już anulowana");
        }

        checkFlightNotDeparted(reservation.getFlight());

        reservation.setStatus(ReservationStatus.CANCELLED);
        return toResponse(reservation);
    }

    @Transactional
    public void deleteReservation(Long id) {
        Reservation reservation = findReservationOrThrow(id);
        reservationRepository.delete(reservation);
    }

    // helper method

    private Reservation findReservationOrThrow(Long id) {
        return reservationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono rezerwacji o ID: " + id));
    }

    private void checkFlightNotDeparted(Flight flight) {
        if (flight.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Operacja niedozwolona — lot już się odbył");
        }
    }

    private Passenger findOrCreatePassenger(ReservationDto.CreateRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        return passengerRepository.findByEmail(normalizedEmail)
                .orElseGet(() -> passengerRepository.save(Passenger.builder()
                        .firstName(request.firstName().trim())
                        .lastName(request.lastName().trim())
                        .email(normalizedEmail)
                        .phoneNumber(normalizePhoneNumber(request.phoneNumber()))
                        .build()));
    }

    private String normalizePhoneNumber(String phoneNumber) {
        return phoneNumber.trim().replaceAll("[\\s\\-()]", "");
    }

    private String generateReservationNumber() {
        return "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private ReservationDto.Response toResponse(Reservation r) {
        Flight flight = r.getFlight();
        Passenger passenger = r.getPassenger();
        boolean departed = flight.getDepartureTime().isBefore(LocalDateTime.now());

        return new ReservationDto.Response(
                r.getId(),
                r.getReservationNumber(),
                flight.getId(),
                flight.getFlightNumber(),
                flight.getOrigin().name(),
                flight.getDestination().name(),
                flight.getDepartureTime(),
                r.getSeatNumber(),
                r.getStatus(),
                passenger.getId(),
                passenger.getFirstName() + " " + passenger.getLastName(),
                passenger.getEmail(),
                passenger.getPhoneNumber(),
                departed,
                r.getCreatedAt()
        );
    }
}
