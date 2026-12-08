import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Passenger, PassengerRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class PassengerService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/passengers`;

  getAll(): Observable<Passenger[]> {
    return this.http.get<Passenger[]>(this.url);
  }

  getById(id: number): Observable<Passenger> {
    return this.http.get<Passenger>(`${this.url}/${id}`);
  }

  create(req: PassengerRequest): Observable<Passenger> {
    return this.http.post<Passenger>(this.url, req);
  }

  update(id: number, req: PassengerRequest): Observable<Passenger> {
    return this.http.put<Passenger>(`${this.url}/${id}`, req);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}