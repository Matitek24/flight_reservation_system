import { Routes } from '@angular/router';
import { FlightsList } from './pages/flights-list/flights-list';
import { AdminFlights } from './pages/admin-flights/admin-flights';
import { Booking } from './pages/booking/booking';
import { MyReservations } from './pages/my-reservations/my-reservations';
import { AdminPassengers } from './pages/admin-passengers/admin-passengers';
import { AdminReservations } from './pages/admin-reservations/admin-reservations';

export const routes: Routes = [
    { path: '', redirectTo: 'flights', pathMatch: 'full' },
    { path: 'flights', component: FlightsList },
    { path: 'flights/:id/book', component: Booking },
    { path: 'admin/flights', component: AdminFlights },
    { path: 'my-reservations', component: MyReservations },
    { path: 'admin/passengers', component: AdminPassengers },
    { path: 'admin/reservations', component: AdminReservations },
    { path: '**', redirectTo: 'flights' }
  ];