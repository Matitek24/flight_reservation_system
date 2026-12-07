package admin.backend.controller;

import admin.backend.dto.FlightDto;
import admin.backend.model.Flight;
import admin.backend.service.FlightService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final FlightService flightService;

    public FlightController(FlightService fS){
        this.flightService = fS;
    }

    @GetMapping
    public List<FlightDto.Response> getAllFlights() {
        return flightService.getAllFlights();
    }
    @GetMapping("/{id}")
    public FlightDto.Response getFlightById(@PathVariable Long id) {
        return flightService.getFlightById(id);
    }

    @GetMapping("/{id}/occupied-seats")
    public List<String> getOccupiedSeats(@PathVariable Long id){
        return flightService.getOccupiedSeats(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlightDto.Response createFlight(@Valid @RequestBody FlightDto.Request request){
        return flightService.createFlight(request);
    }

    @PutMapping("/{id}")
    public FlightDto.Response updateFlight(@PathVariable Long id,
                                           @Valid @RequestBody FlightDto.Request request){
        return flightService.updateFlight(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFlight(@PathVariable Long id){
        flightService.deleteFlight(id);
    }


}
