package admin.backend.controller;

import admin.backend.dto.PassengerDto;
import admin.backend.model.Passenger;
import admin.backend.service.FlightService;
import admin.backend.service.PassengerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/passengers")
public class PassengerController {

    private final PassengerService passengerService;

    public PassengerController(PassengerService pS){
        this.passengerService = pS;
    }

    @GetMapping
    public List<PassengerDto.Response> getAllPassenger(){
        return passengerService.getAllPassengers();
    }

    @GetMapping("/{id}")
    public PassengerDto.Response getPassengerById(@PathVariable Long id) {
        return passengerService.getPassengerById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PassengerDto.Response createPassenger(@Valid @RequestBody PassengerDto.Request request) {
        return passengerService.createPassenger(request);
    }

    @PutMapping("/{id}")
    public PassengerDto.Response updatePassenger(@PathVariable Long id,
                                                 @Valid @RequestBody PassengerDto.Request request) {
        return passengerService.updatePassenger(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePassenger(@PathVariable Long id) {
        passengerService.deletePassenger(id);
    }

}
