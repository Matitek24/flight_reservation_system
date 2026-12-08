package admin.backend.service;

import admin.backend.dto.PassengerDto;
import admin.backend.exception.ConflictException;
import admin.backend.exception.ResourceNotFoundException;
import admin.backend.model.Passenger;
import admin.backend.repository.PassengerRepository;
import admin.backend.repository.ReservationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PassengerService {
    private final PassengerRepository passengerRepository;
    private final ReservationRepository reservationRepository;

    public PassengerService(PassengerRepository pR, ReservationRepository rR){
        this.passengerRepository = pR;
        this.reservationRepository = rR;
    }

    @Transactional(readOnly = true)
    public List<PassengerDto.Response> getAllPassengers(){
        return passengerRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PassengerDto.Response getPassengerById(Long id){
        Passenger passenger = findPassengerOrThrow(id);
        return toResponse(passenger);
    }

    @Transactional
    public void deletePassenger(Long id){
        Passenger passenger = findPassengerOrThrow(id);
        if(reservationRepository.existsByPassengerId(id)){
            throw new ConflictException("Nie mozna pasazera usunac bo ma rezerwacje");
        }
        passengerRepository.delete(passenger);
    }

    @Transactional
    public PassengerDto.Response createPassenger(PassengerDto.Request request){
        String normalizeMail = normalizeEmail(request.email());

        if (passengerRepository.existsByEmail(normalizeMail)) {
            throw new ConflictException("Pasazer z adresem " + normalizeMail + " Juz istnieje");
        }

        Passenger passenger = Passenger.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(normalizeMail)
                .phoneNumber(normalizePhoneNumber(request.phoneNumber()))
                .build();

        return toResponse(passengerRepository.save(passenger));
    }

    @Transactional
    public PassengerDto.Response updatePassenger(Long id, PassengerDto.Request request) {
        Passenger passenger = findPassengerOrThrow(id);
        String normalizedEmail = normalizeEmail(request.email());

        boolean emailChanged = !passenger.getEmail().equals(normalizedEmail);
        if (emailChanged && passengerRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Adres email " + normalizedEmail + " jest już zajęty przez innego pasażera");
        }

        passenger.setFirstName(request.firstName().trim());
        passenger.setLastName(request.lastName().trim());
        passenger.setEmail(normalizedEmail);
        passenger.setPhoneNumber(normalizePhoneNumber(request.phoneNumber().trim()));

        return toResponse(passenger);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private Passenger findPassengerOrThrow(Long id){
        return passengerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono pasazera o ID: " + id));
    }
    private String normalizePhoneNumber(String phoneNumber) {
        return phoneNumber.trim().replaceAll("[\\s\\-()]", "");
    }
    private PassengerDto.Response toResponse(Passenger passenger){
        return new PassengerDto.Response(
                passenger.getId(),
                passenger.getFirstName(),
                passenger.getLastName(),
                passenger.getEmail(),
                passenger.getPhoneNumber()
        );
    }
}
