import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReservationService } from '../../services/reservation';
import { Reservation } from '../../models/api.models';

@Component({
  selector: 'app-my-reservations',
  imports: [DatePipe, FormsModule],
  templateUrl: './my-reservations.html',
  styleUrl: './my-reservations.scss'
})
export class MyReservations {
  private reservationService = inject(ReservationService);

  query = '';
  reservations = signal<Reservation[]>([]);
  searched = signal(false);
  loading = signal(false);
  error = signal<string | null>(null);
  success = signal<string | null>(null);

  editingId = signal<number | null>(null);
  newSeat = '';

  search(): void {
    const q = this.query.trim();
    if (!q) return;

    this.loading.set(true);
    this.error.set(null);
    this.success.set(null);
    this.editingId.set(null);

    if (q.includes('@')) {
      this.reservationService.getByEmail(q).subscribe({
        next: (data) => {
          this.reservations.set(data);
          this.searched.set(true);
          this.loading.set(false);
        },
        error: () => {
          this.reservations.set([]);
          this.searched.set(true);
          this.error.set('Nie znaleziono rezerwacji dla tego adresu email.');
          this.loading.set(false);
        }
      });
    } else {
      this.reservationService.getByNumber(q).subscribe({
        next: (data) => {
          this.reservations.set([data]);
          this.searched.set(true);
          this.loading.set(false);
        },
        error: () => {
          this.reservations.set([]);
          this.searched.set(true);
          this.error.set('Nie znaleziono rezerwacji o podanym numerze.');
          this.loading.set(false);
        }
      });
    }
  }

  startSeatEdit(res: Reservation): void {
    this.editingId.set(res.id);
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
        this.editingId.set(null);
        this.success.set(`Zmieniono miejsce na ${updated.seatNumber}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się zmienić miejsca (sprawdź format, np. 12A, lub dostępność).');
      }
    });
  }

  cancelReservation(res: Reservation): void {
    if (!confirm(`Czy na pewno chcesz anulować rezerwację ${res.reservationNumber}?`)) {
      return;
    }

    this.error.set(null);
    this.success.set(null);

    this.reservationService.cancel(res.id).subscribe({
      next: (updated) => {
        this.reservations.update((list) =>
          list.map((r) => (r.id === res.id ? updated : r))
        );
        this.success.set(`Rezerwacja ${res.reservationNumber} została anulowana.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie udało się anulować rezerwacji.');
      }
    });
  }
}