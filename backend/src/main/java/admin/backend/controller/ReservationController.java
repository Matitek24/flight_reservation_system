package admin.backend.controller;

import admin.backend.dto.ReservationDto;
import admin.backend.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<ReservationDto.Response> getReservations() {
        return reservationService.getAllReservations();
    }
    @GetMapping("/email/{email}")
    public List<ReservationDto.Response> getReservationsByMail(@PathVariable String email){
        return reservationService.getReservationsByPassengerEmail(email);
    }

    @GetMapping("/{id}")
    public ReservationDto.Response getReservationById(@PathVariable Long id) {
        return reservationService.getReservationById(id);
    }

    @GetMapping("/number/{reservationNumber}")
    public ReservationDto.Response getReservationByNumber(@PathVariable String reservationNumber) {
        return reservationService.getReservationByNumber(reservationNumber);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto.Response createReservation(@Valid @RequestBody ReservationDto.CreateRequest request) {
        return reservationService.createReservation(request);
    }

    @PatchMapping("/{id}/seat")
    public ReservationDto.Response updateSeat(
            @PathVariable Long id, @Valid @RequestBody ReservationDto.UpdateSeatRequest request) {
        return reservationService.updateSeat(id, request);
    }

    @PatchMapping("/{id}/cancel")
    public ReservationDto.Response cancelReservation(@PathVariable Long id) {
        return reservationService.cancelReservation(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReservation(@PathVariable Long id) {
        reservationService.deleteReservation(id);
    }
}