import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { FlightService } from '../../services/flight';
import { ReservationService } from '../../services/reservation';
import { Flight, Reservation } from '../../models/api.models';

@Component({
  selector: 'app-booking',
  imports: [DatePipe, FormsModule, RouterLink],
  templateUrl: './booking.html',
  styleUrl: './booking.scss'
})
export class Booking implements OnInit {
  private route = inject(ActivatedRoute);
  private flightService = inject(FlightService);
  private reservationService = inject(ReservationService);

  private readonly letters = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I'];

  flight = signal<Flight | null>(null);
  occupiedSeats = signal<Set<string>>(new Set());
  selectedSeat = signal<string | null>(null);

  loading = signal(true);
  submitting = signal(false);
  error = signal<string | null>(null);
  confirmed = signal<Reservation | null>(null);

  firstName = '';
  lastName = '';
  email = '';
  phoneNumber = '';

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    forkJoin({
      flight: this.flightService.getById(id),
      occupied: this.flightService.getOccupiedSeats(id)
    }).subscribe({
      next: ({ flight, occupied }) => {
        this.flight.set(flight);
        this.occupiedSeats.set(new Set(occupied));
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Nie udało się załadować danych lotu.');
        this.loading.set(false);
      }
    });
  }

  get rows(): number[] {
    const count = this.flight()?.rowsCount ?? 0;
    return Array.from({ length: count }, (_, i) => i + 1);
  }

  get seatLetters(): string[] {
    const count = this.flight()?.seatsPerRow ?? 0;
    return this.letters.slice(0, count);
  }

  isOccupied(seat: string): boolean {
    return this.occupiedSeats().has(seat);
  }

  selectSeat(seat: string): void {
    if (this.isOccupied(seat)) return;
    this.selectedSeat.set(seat);
    this.error.set(null);
  }

  submit(form: NgForm): void {

    if (form.invalid) {
      form.form.markAllAsTouched();
      return;
    }
    const flight = this.flight();
    const seat = this.selectedSeat();
    if (!flight || !seat) {
      this.error.set('Wybierz wolne miejsce na mapie samolotu.');
      return;
    }

    this.submitting.set(true);
    this.error.set(null);

    this.reservationService.create({
      flightId: flight.id,
      seatNumber: seat,
      firstName: this.firstName.trim(),
      lastName: this.lastName.trim(),
      email: this.email.trim(),
      phoneNumber: this.phoneNumber.trim()
    }).subscribe({
      next: (res) => {
        this.confirmed.set(res);
        this.submitting.set(false);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się utworzyć rezerwacji. Sprawdź dane.');
        this.submitting.set(false);
        this.flightService.getOccupiedSeats(flight.id).subscribe((occupied) => {
          this.occupiedSeats.set(new Set(occupied));
        });
      }
    });
  }
}