export type TripType = 'ONE_WAY' | 'ROUND_TRIP';
export type ReservationStatus = 'CONFIRMED' | 'CANCELLED';

export interface AirportDto {
  code: string;
  city: string;
  name: string;
  country: string;
}

export interface Flight {
  id: number;
  flightNumber: string;
  origin: AirportDto;
  destination: AirportDto;
  departureTime: string;
  durationMinutes: number;
  tripType: TripType;
  rowsCount: number;
  seatsPerRow: number;
}

export interface FlightRequest {
  flightNumber: string;
  origin: string;       
  destination: string;  
  departureTime: string;
  durationMinutes: number;
  tripType: TripType;
  rowsCount: number;
  seatsPerRow: number;
}

export interface Passenger {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
}

export type PassengerRequest = Omit<Passenger, 'id'>;

export interface Reservation {
  id: number;
  reservationNumber: string;
  flightId: number;
  flightNumber: string;
  origin: string;
  destination: string;
  departureTime: string;
  seatNumber: string;
  status: ReservationStatus;
  passengerId: number;
  passengerFullName: string;
  passengerEmail: string;
  passengerPhone: string;
  departed: boolean;
  createdAt: string;
}

export interface CreateReservationRequest {
  flightId: number;
  seatNumber: string;
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
}

export interface UpdateSeatRequest {
  seatNumber: string;
}