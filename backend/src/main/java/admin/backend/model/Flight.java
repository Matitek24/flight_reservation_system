package admin.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "flights")
@Getter
@Setter
@NoArgsConstructor
public class Flight {

    public Flight(String flightNumber, Airport origin, Airport destination,
                  LocalDateTime departureTime, Integer durationMinutes,
                  TripType tripType, Integer rowsCount, Integer seatsPerRow) {
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departureTime = departureTime;
        this.durationMinutes = durationMinutes;
        this.tripType = tripType;
        this.rowsCount = rowsCount;
        this.seatsPerRow = seatsPerRow;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "flight_number", nullable = false, length = 20)
    private String flightNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 100)
    private Airport origin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 100)
    private Airport destination;

    @Column(name = "departure_time", nullable = false)
    private LocalDateTime departureTime;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "trip_type", nullable = false, length = 20)
    private TripType tripType;

    @Column(name = "rows_count", nullable = false)
    private Integer rowsCount;

    @Column(name = "seats_per_row", nullable = false)
    private Integer seatsPerRow;

}
