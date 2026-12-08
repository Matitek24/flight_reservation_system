import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CreateReservationRequest, Reservation, UpdateSeatRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/reservations`;

  getAll(): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(this.url);
  }

  getById(id: number): Observable<Reservation> {
    return this.http.get<Reservation>(`${this.url}/${id}`);
  }

  getByEmail(email: string): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(`${this.url}/email/${encodeURIComponent(email)}`);
  }

  getByNumber(reservationNumber: string): Observable<Reservation> {
    return this.http.get<Reservation>(`${this.url}/number/${encodeURIComponent(reservationNumber)}`);
  }

  create(req: CreateReservationRequest): Observable<Reservation> {
    return this.http.post<Reservation>(this.url, req);
  }

  updateSeat(id: number, seatNumber: string): Observable<Reservation> {
    const body: UpdateSeatRequest = { seatNumber };
    return this.http.patch<Reservation>(`${this.url}/${id}/seat`, body);
  }

  cancel(id: number): Observable<Reservation> {
    return this.http.patch<Reservation>(`${this.url}/${id}/cancel`, {});
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}