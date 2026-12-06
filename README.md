## Architektura bazy danych

Baza danych oparta jest na **PostgreSQL**, a jej schemat jest zarządzany wersjonowanymi migracjami **Liquibase** (`src/main/resources/db/changelog/`). Hibernate działa w trybie `validate`, co gwarantuje pełną zgodność encji JPA ze schematem bazy.

### Diagram ERD

```mermaid
erDiagram
    FLIGHTS ||--o{ RESERVATIONS : "has"
    PASSENGERS ||--o{ RESERVATIONS : "makes"

    FLIGHTS {
        BIGSERIAL id PK
        VARCHAR flight_number
        VARCHAR origin
        VARCHAR destination
        TIMESTAMP departure_time
        INTEGER duration_minutes
        VARCHAR trip_type "ONE_WAY | ROUND_TRIP"
        INTEGER rows_count
        INTEGER seats_per_row
    }

    PASSENGERS {
        BIGSERIAL id PK
        VARCHAR first_name
        VARCHAR last_name
        VARCHAR email UK
        VARCHAR phone_number
    }

    RESERVATIONS {
        BIGSERIAL id PK
        VARCHAR reservation_number UK
        BIGINT flight_id FK
        BIGINT passenger_id FK
        VARCHAR seat_number
        VARCHAR status "CONFIRMED | CANCELLED"
        TIMESTAMP created_at
    }
```

### Kluczowe decyzje projektowe

* **Ochrona przed podwójną rezerwacją (Race Condition) i ponowną rezerwacją miejsca:**
  Zamiast usuwać rekordy z tabeli `reservations`, anulowanie zmienia ich status na `CANCELLED`. Aby zagwarantować brak podwójnej rezerwacji tego samego miejsca (nawet przy równoległych żądaniach) i jednocześnie pozwolić na ponowne zajęcie anulowanego fotela, zastosowano w PostgreSQL **Partial Unique Index**:
  ```sql
  CREATE UNIQUE INDEX uq_flight_active_seat
      ON reservations (flight_id, seat_number)
      WHERE status = 'CONFIRMED';
  ```
* **Modelowanie siatki miejsc:**
  Tabela `flights` przechowuje wymiary kabiny (`rows_count`, `seats_per_row`), natomiast konkretne zajęte miejsca (`seat_number`, np. `12A`) przypisane są do rezerwacji. Pozwala to uniknąć generowania setek pustych rekordów dla każdego lotu i ułatwia dynamiczne budowanie mapy miejsc na froncie.
* **Normalizacja danych:**
  Tabela `reservations` przechowuje wyłącznie klucze obce (`flight_id`, `passenger_id`), a pełne dane pasażera i lotu są składane w warstwie DTO.
* **Status wylotu (`departed`):**
  Informacja o tym, czy lot już się odbył, nie jest zapisywana jako statyczna kolumna w bazie, lecz wyliczana dynamicznie na podstawie `departure_time` względem bieżącego czasu.