package admin.backend.service;

import admin.backend.dto.AirportDto;
import admin.backend.dto.FlightDto;
import admin.backend.dto.PassengerDto;
import admin.backend.model.Airport;
import admin.backend.model.Flight;
import admin.backend.model.Passenger;
import admin.backend.model.ReservationStatus;
import admin.backend.repository.FlightRepository;
import admin.backend.repository.PassengerRepository;
import admin.backend.repository.ReservationRepository;
import lombok.Getter;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;


@Service
public class FlightService {
    private final FlightRepository flightRepository;
    private final ReservationRepository reservationRepository;

    public FlightService(FlightRepository fR, ReservationRepository rR){
        this.flightRepository = fR;
        this.reservationRepository = rR;
    }

    @Transactional(readOnly = true)
    public List<FlightDto.Response> getAllFlights(){
        return flightRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getOccupiedSeats(Long flightId) {
        findFlightOrThrowException(flightId);
        return reservationRepository.findSeatNumbersByFlightIdAndStatus(
                flightId, ReservationStatus.CONFIRMED
        );
    }

    @Transactional(readOnly = true)
    public FlightDto.Response getFlightById(Long id){
        Flight flight = findFlightOrThrowException(id);
        return toResponse(flight);
    }

    @Transactional
    public FlightDto.Response createFlight(FlightDto.Request request){
        validateRoute(request.origin(), request.destination());
        Flight flight = new Flight(
                request.flightNumber().trim().toUpperCase(),
                request.origin(),
                request.destination(),
                request.departureTime(),
                request.durationMinutes(),
                request.tripType(),
                request.rowsCount(),
                request.seatsPerRow()
        );

        Flight saved = flightRepository.save(flight);
        return toResponse(saved);

    }

    @Transactional
    public FlightDto.Response updateFlight(Long id, FlightDto.Request request){
        validateRoute(request.origin(), request.destination());
        Flight flight = findFlightOrThrowException(id);

        flight.setFlightNumber(request.flightNumber().trim().toUpperCase());
        flight.setOrigin(request.origin());
        flight.setDestination(request.destination());
        flight.setDepartureTime(request.departureTime());
        flight.setDurationMinutes(request.durationMinutes());
        flight.setTripType(request.tripType());
        flight.setRowsCount(request.rowsCount());
        flight.setSeatsPerRow(request.seatsPerRow());

        return toResponse(flight);
    }

    @Transactional
    public void deleteFlight(Long id){
        Flight flight = findFlightOrThrowException(id);

        // protect of deleting flight with any resevation
        if(reservationRepository.existsByFlightId(id)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "nie mozna usunac tego lotu bo ma rezerwacje"
            );
        }
        flightRepository.delete(flight);
    }

    // Help Methods

    private Flight findFlightOrThrowException(Long id){
        return flightRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Nie znaleziono lotu o ID: " + id
        ));
    }
    private void validateRoute(Airport origin, Airport destination) {
        if (origin == destination) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Lotnisko wylotu i przylotu nie mogą być takie same"
            );
        }
    }

    private FlightDto.Response toResponse(Flight flight){
        return new FlightDto.Response(
                flight.getId(),
                flight.getFlightNumber(),
                AirportDto.from(flight.getOrigin()),
                AirportDto.from(flight.getDestination()),
                flight.getDepartureTime(),
                flight.getDurationMinutes(),
                flight.getTripType(),
                flight.getRowsCount(),
                flight.getSeatsPerRow()
        );
    }
}
