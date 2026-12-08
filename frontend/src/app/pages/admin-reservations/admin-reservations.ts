import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReservationService } from '../../services/reservation';
import { Reservation } from '../../models/api.models';

@Component({
  selector: 'app-admin-reservations',
  imports: [DatePipe, FormsModule],
  templateUrl: './admin-reservations.html',
  styleUrl: './admin-reservations.scss'
})
export class AdminReservations implements OnInit {
  private reservationService = inject(ReservationService);

  reservations = signal<Reservation[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);
  success = signal<string | null>(null);

  editingSeatId = signal<number | null>(null);
  newSeat = '';

  ngOnInit(): void {
    this.loadReservations();
  }

  loadReservations(): void {
    this.loading.set(true);
    this.reservationService.getAll().subscribe({
      next: (data) => {
        this.reservations.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Nie udało się pobrać listy rezerwacji.');
        this.loading.set(false);
      }
    });
  }

  startSeatEdit(res: Reservation): void {
    this.editingSeatId.set(res.id);
    this.newSeat = res.seatNumber;
    this.error.set(null);
    this.success.set(null);
  }

  saveSeat(id: number): void {
    const seat = this.newSeat.trim().toUpperCase();
    if (!seat) return;

    this.reservationService.updateSeat(id, seat).subscribe({
      next: (updated) => {
        this.reservations.update((list) =>
          list.map((r) => (r.id === id ? updated : r))
        );
        this.editingSeatId.set(null);
        this.success.set(`Zmieniono miejsce na ${updated.seatNumber}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się zmienić miejsca.');
      }
    });
  }

  cancel(res: Reservation): void {
    if (!confirm(`Anulować rezerwację ${res.reservationNumber}?`)) return;

    this.error.set(null);
    this.success.set(null);

    this.reservationService.cancel(res.id).subscribe({
      next: (updated) => {
        this.reservations.update((list) =>
          list.map((r) => (r.id === res.id ? updated : r))
        );
        this.success.set(`Anulowano rezerwację ${res.reservationNumber}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się anulować rezerwacji.');
      }
    });
  }

  delete(res: Reservation): void {
    if (!confirm(`Usunąć trwale rezerwację ${res.reservationNumber} z bazy?`)) return;

    this.error.set(null);
    this.success.set(null);

    this.reservationService.delete(res.id).subscribe({
      next: () => {
        this.reservations.update((list) => list.filter((r) => r.id !== res.id));
        this.success.set(`Usunięto rezerwację ${res.reservationNumber}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się usunąć rezerwacji.');
      }
    });
  }
}