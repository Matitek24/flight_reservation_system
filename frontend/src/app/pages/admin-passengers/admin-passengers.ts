import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { PassengerService } from '../../services/passenger';
import { Passenger, PassengerRequest } from '../../models/api.models';

@Component({
  selector: 'app-admin-passengers',
  imports: [FormsModule],
  templateUrl: './admin-passengers.html',
  styleUrl: './admin-passengers.scss'
})
export class AdminPassengers implements OnInit {
  private passengerService = inject(PassengerService);

  passengers = signal<Passenger[]>([]);
  loading = signal(true);
  saving = signal(false);
  error = signal<string | null>(null);
  success = signal<string | null>(null);
  editingId = signal<number | null>(null);

  form: PassengerRequest = this.emptyForm();

  ngOnInit(): void {
    this.loadPassengers();
  }

  loadPassengers(): void {
    this.loading.set(true);
    this.passengerService.getAll().subscribe({
      next: (data) => {
        this.passengers.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Nie udało się pobrać listy pasażerów.');
        this.loading.set(false);
      }
    });
  }

  submit(form: NgForm): void {
    if (form.invalid) {
      form.form.markAllAsTouched();
      return;
    }
  
    this.saving.set(true);
    this.error.set(null);
    this.success.set(null);
  
    const payload: PassengerRequest = {
      firstName: this.form.firstName.trim(),
      lastName: this.form.lastName.trim(),
      email: this.form.email.trim(),
      phoneNumber: this.form.phoneNumber.trim()
    };
  
    const id = this.editingId();
    const request$ = id
      ? this.passengerService.update(id, payload)
      : this.passengerService.create(payload);
  
    request$.subscribe({
      next: () => {
        this.success.set(id ? 'Zaktualizowano dane pasażera.' : 'Dodano nowego pasażera.');
        this.resetForm(form);
        this.loadPassengers();
        this.saving.set(false);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Błąd zapisu pasażera (sprawdź poprawność i unikalność adresu email).');
        this.saving.set(false);
      }
    });
  }
  
  resetForm(form?: NgForm): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
    form?.resetForm(this.form);
  }

  edit(p: Passenger): void {
    this.editingId.set(p.id);
    this.error.set(null);
    this.success.set(null);
    this.form = {
      firstName: p.firstName,
      lastName: p.lastName,
      email: p.email,
      phoneNumber: p.phoneNumber
    };
  }

  delete(p: Passenger): void {
    if (!confirm(`Usunąć pasażera ${p.firstName} ${p.lastName}?`)) return;
    if (this.editingId() === p.id) this.resetForm();
    this.error.set(null);
    this.success.set(null);

    this.passengerService.delete(p.id).subscribe({
      next: () => {
        this.passengers.update((list) => list.filter((item) => item.id !== p.id));
        this.success.set(`Usunięto pasażera ${p.firstName} ${p.lastName}.`);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Nie można usunąć pasażera (prawdopodobnie ma przypisane rezerwacje).');
      }
    });
  }


  private emptyForm(): PassengerRequest {
    return {
      firstName: '',
      lastName: '',
      email: '',
      phoneNumber: ''
    };
  }
}