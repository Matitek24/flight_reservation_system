import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FlightService } from '../../services/flight';
import { Flight } from '../../models/api.models';

@Component({
  selector: 'app-flights-list',
  imports: [DatePipe, RouterLink],
  templateUrl: './flights-list.html',
  styleUrl: './flights-list.scss'
})
export class FlightsList implements OnInit {
  private flightService = inject(FlightService);

  flights = signal<Flight[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);

  ngOnInit(): void {
    this.flightService.getAll().subscribe({
      next: (data) => {
        this.flights.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Nie udało się pobrać listy lotów. Sprawdź, czy backend działa.');
        this.loading.set(false);
      }
    });
  }

  formatDuration(minutes: number): string {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return h > 0 ? `${h}h ${m}m` : `${m}m`;
  }
}