import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Flight, FlightRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class FlightService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/flights`;

  getAll(): Observable<Flight[]> {
    return this.http.get<Flight[]>(this.url);
  }

  getById(id: number): Observable<Flight> {
    return this.http.get<Flight>(`${this.url}/${id}`);
  }

  getOccupiedSeats(id: number): Observable<string[]> {
    return this.http.get<string[]>(`${this.url}/${id}/occupied-seats`);
  }

  create(req: FlightRequest): Observable<Flight> {
    return this.http.post<Flight>(this.url, req);
  }

  update(id: number, req: FlightRequest): Observable<Flight> {
    return this.http.put<Flight>(`${this.url}/${id}`, req);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}