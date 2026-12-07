package admin.backend.service;

import admin.backend.dto.PassengerDto;
import admin.backend.exception.ConflictException;
import admin.backend.exception.ResourceNotFoundException;
import admin.backend.model.Passenger;
import admin.backend.repository.PassengerRepository;
import admin.backend.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PassengerServiceTest {

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private PassengerService passengerService;

    @Test
    void createPassenger_shouldNormalizeDataAndSave() {
        PassengerDto.Request request = new PassengerDto.Request(
                "  Jan  ",
                "  Kowalski  ",
                "  Jan.Kowalski@Example.com  ",
                "  +48 500 600 700  "
        );

        when(passengerRepository.existsByEmail("jan.kowalski@example.com")).thenReturn(false);
        when(passengerRepository.save(any(Passenger.class)))
                .thenAnswer(obj -> obj.getArgument(0));

        PassengerDto.Response response = passengerService.createPassenger(request);

        assertThat(response.firstName()).isEqualTo("Jan");
        assertThat(response.lastName()).isEqualTo("Kowalski");
        assertThat(response.email()).isEqualTo("jan.kowalski@example.com");
        assertThat(response.phoneNumber()).isEqualTo("+48500600700");
        verify(passengerRepository).save(any(Passenger.class));
    }

    @Test
    void createPassenger_shouldThrowConflictException_whenEmailAlreadyExists() {

        PassengerDto.Request request = new PassengerDto.Request(
                "Jan", "Kowalski", "JAN@example.com", "+48500600700"
        );
        when(passengerRepository.existsByEmail("jan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> passengerService.createPassenger(request))
                .isInstanceOf(ConflictException.class);

        verify(passengerRepository, never()).save(any());
    }

    @Test
    void updatePassenger_shouldNotCheckEmailUniqueness_whenEmailUnchanged() {
        Passenger existing = samplePassenger();
        PassengerDto.Request request = new PassengerDto.Request(
                "Jan", "Kowalski", "  JAN@example.com  ", "+48999999999"
        );

        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));

        PassengerDto.Response response = passengerService.updatePassenger(1L, request);

        assertThat(response.phoneNumber()).isEqualTo("+48999999999");
        assertThat(response.email()).isEqualTo("jan@example.com");
        verify(passengerRepository, never()).existsByEmail(any());
    }

    @Test
    void updatePassenger_shouldUpdateEmail_whenNewEmailIsAvailable() {
        Passenger existing = samplePassenger();
        PassengerDto.Request request = new PassengerDto.Request(
                "Jan", "Nowak", "  Nowy@Example.com  ", "+48999999999"
        );

        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(passengerRepository.existsByEmail("nowy@example.com")).thenReturn(false);

        PassengerDto.Response response = passengerService.updatePassenger(1L, request);

        assertThat(response.lastName()).isEqualTo("Nowak");
        assertThat(response.email()).isEqualTo("nowy@example.com");
        verify(passengerRepository).existsByEmail("nowy@example.com");
    }


    @Test
    void updatePassenger_shouldThrowConflictException_whenNewEmailIsUnavailable() {
        Passenger existing =samplePassenger();
        PassengerDto.Request request = new PassengerDto.Request(
                "Jan", "Nowak", "  Nowy@Example.com  ", "+48999999999"
        );

        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(passengerRepository.existsByEmail("nowy@example.com")).thenReturn(true);


        assertThatThrownBy(() -> passengerService.updatePassenger(1L, request))
                .isInstanceOf(ConflictException.class);
    }


    @Test
    void deletePassenger_shouldDeletePassenger_whenNoReservationsExist() {
        Passenger existing = samplePassenger();
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByPassengerId(1L)).thenReturn(false);

        passengerService.deletePassenger(1L);

        verify(passengerRepository).delete(existing);
    }

    @Test
    void deletePassenger_shouldThrowConflictException_whenPassengerHasReservations() {

        Passenger existing =samplePassenger();
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationRepository.existsByPassengerId(1L)).thenReturn(true);

        assertThatThrownBy(() -> passengerService.deletePassenger(1L))
                .isInstanceOf(ConflictException.class);

        verify(passengerRepository, never()).delete(any());
    }

    @Test
    void getPassengerById_shouldThrowResourceNotFoundException_whenPassengerDoesNotExist() {
        when(passengerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passengerService.getPassengerById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
    private Passenger samplePassenger(){
        return Passenger.builder()
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .phoneNumber("+48111111111")
                .build();
    }
}
