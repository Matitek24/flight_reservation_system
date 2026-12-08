import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FlightService } from '../../services/flight';
import { Flight, FlightRequest, TripType } from '../../models/api.models';

@Component({
  selector: 'app-admin-flights',
  imports: [DatePipe, FormsModule],
  templateUrl: './admin-flights.html',
  styleUrl: './admin-flights.scss'
})
export class AdminFlights implements OnInit {
  private flightService = inject(FlightService);

  flights = signal<Flight[]>([]);
  loading = signal(true);
  saving = signal(false);
  error = signal<string | null>(null);
  success = signal<string | null>(null);

  editingId = signal<number | null>(null);

  readonly airports = [
    { code: 'WAW', label: 'WAW — Warszawa (Chopina)' },
    { code: 'KRK', label: 'KRK — Kraków (Balice)' },
    { code: 'GDN', label: 'GDN — Gdańsk (Rębiechowo)' },
    { code: 'MUC', label: 'MUC — Monachium' },
    { code: 'FRA', label: 'FRA — Frankfurt' },
    { code: 'LHR', label: 'LHR — Londyn (Heathrow)' },
    { code: 'CDG', label: 'CDG — Paryż (CDG)' },
    { code: 'JFK', label: 'JFK — Nowy Jork (JFK)' }
  ];

  form: FlightRequest = this.emptyForm();

  ngOnInit(): void {
    this.loadFlights();
  }

  loadFlights(): void {
    this.loading.set(true);
    this.flightService.getAll().subscribe({
      next: (data) => {
        this.flights.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Nie udało się pobrać listy lotów.');
        this.loading.set(false);
      }
    });
  }

  submit(): void {
    this.saving.set(true);
    this.error.set(null);
    this.success.set(null);

    const payload: FlightRequest = {
      ...this.form,
      flightNumber: this.form.flightNumber.trim().toUpperCase(),
      origin: this.form.origin.trim().toUpperCase(),
      destination: this.form.destination.trim().toUpperCase()
    };

    const id = this.editingId();
    const request$ = id
      ? this.flightService.update(id, payload)
      : this.flightService.create(payload);

    request$.subscribe({
      next: () => {
        this.success.set(id ? 'Zaktualizowano lot.' : 'Dodano nowy lot.');
        this.resetForm();
        this.loadFlights();
        this.saving.set(false);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Błąd zapisu lotu. Sprawdź kody lotnisk (Airport enum) i datę w przyszłości.');
        this.saving.set(false);
      }
    });
  }

  edit(flight: Flight): void {
    this.editingId.set(flight.id);
    this.error.set(null);
    this.success.set(null);
    this.form = {
      flightNumber: flight.flightNumber,
      origin: flight.origin.code,
      destination: flight.destination.code,
      departureTime: flight.departureTime.slice(0, 16),
      durationMinutes: flight.durationMinutes,
      tripType: flight.tripType,
      rowsCount: flight.rowsCount,
      seatsPerRow: flight.seatsPerRow
    };
  }

  delete(flight: Flight): void {
    if (!confirm(`Usunąć lot ${flight.flightNumber}?`)) return;

    this.error.set(null);
    this.success.set(null);

    this.flightService.delete(flight.id).subscribe({
      next: () => {
        this.flights.update((list) => list.filter((f) => f.id !== flight.id));
        this.success.set(`Usunięto lot ${flight.flightNumber}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie można usunąć lotu (prawdopodobnie ma przypisane rezerwacje).');
      }
    });
  }

  resetForm(): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
  }

  private emptyForm(): FlightRequest {
    return {
      flightNumber: '',
      origin: 'WAW',
      destination: 'LHR',
      departureTime: '',
      durationMinutes: 120,
      tripType: 'ONE_WAY' as TripType,
      rowsCount: 10,
      seatsPerRow: 6
    };
  }
}