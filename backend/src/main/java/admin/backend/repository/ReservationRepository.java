package admin.backend.repository;

import admin.backend.model.Reservation;
import admin.backend.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {


    @Query("SELECT r FROM Reservation r JOIN FETCH r.flight JOIN FETCH r.passenger")
    List<Reservation> findAllWithDetails();

    @Query("SELECT r FROM Reservation r JOIN FETCH r.flight JOIN FETCH r.passenger WHERE r.id = :id")
    Optional<Reservation> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT r FROM Reservation r JOIN FETCH r.flight JOIN FETCH r.passenger WHERE r.reservationNumber = :reservationNumber")
    Optional<Reservation> findByReservationNumber(@Param("reservationNumber") String reservationNumber);

    @Query("SELECT r FROM Reservation r JOIN FETCH r.flight JOIN FETCH r.passenger WHERE r.passenger.email = :email")
    List<Reservation> findAllByPassengerEmail(@Param("email") String email);

    boolean existsByFlightIdAndSeatNumberAndStatus(Long flightId, String seatNumber, ReservationStatus status);

    boolean existsByFlightIdAndStatus(Long flightId, ReservationStatus status);

    boolean existsByPassengerIdAndStatus(Long passengerId, ReservationStatus status);

    boolean existsByFlightId(Long flightId);

    boolean existsByPassengerId(Long passengerId);

    @Query("SELECT r.seatNumber FROM Reservation r WHERE r.flight.id = :flightId AND r.status = :status")
    List<String> findSeatNumbersByFlightIdAndStatus(@Param("flightId") Long flightId, @Param("status") ReservationStatus status);
}
