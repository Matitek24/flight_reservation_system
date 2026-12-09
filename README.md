# System Rezerwacji Lotów (Flight Reservation System)

Aplikacja full-stack do zarządzania lotami, pasażerami oraz rezerwacjami miejsc w samolocie. System został podzielony na **Strefę Pasażera** (przeglądanie lotów, interaktywna mapa miejsc, wyszukiwanie i zarządzanie rezerwacją) oraz **Panel Administratora** (pełny CRUD dla wszystkich encji).


---

# Stos technologiczny

| Warstwa | Technologie |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 4.2, Spring Data JPA (Hibernate), Spring Validation, Spring Mail, Spring Security, Liquibase, Springdoc OpenAPI (Swagger) |
| **Baza danych** | PostgreSQL 16 |
| **Frontend** | Angular (Standalone Components, Signals), TypeScript, Bootstrap 5 |
| **Infrastruktura** | Docker, Docker Compose, Nginx (reverse proxy dla `/api` oraz Swagger UI), Mailpit (lokalny serwer SMTP) |
| **Testy** | JUnit 5, Mockito |

---

# Uruchomienie aplikacji (Docker Compose)

Do uruchomienia całego systemu wymagany jest wyłącznie **Docker** (z wtyczką `docker compose`). Schemat bazy wraz z przykładowymi danymi zaciągnie się automatycznie przy pomocy **Liquibase**

```bash
git clone https://github.com/Matitek24/flight_reservation_system.git
cd flight_reservation_system
docker compose up --build
```

### Adresy lokalne po uruchomieniu

Cały ruch przechodzi przez jeden punkt wejścia (Nginx), który serwuje aplikację Angular oraz kieruje zapytania /api i Swaggera do kontenera backendowego:

| Zasób | Adres lokalny |
| :--- | :--- |
| **Aplikacja webowa (Frontend)** | http://localhost:4200 |
| **Dokumentacja API (Swagger UI)** | http://localhost:4200/swagger-ui/index.html |
| **Specyfikacja OpenAPI (JSON)** | http://localhost:4200/v3/api-docs |
| **Podgląd wysłanych emaili (Mailpit)** | http://localhost:8025 |
| **REST API (np. Postman / curl)** | http://localhost:4200/api/flights |


### Konfiguracja i działanie wysyłki emaili

Wszystkie obsługiwane zmienne środowiskowe opisano w pliku `.env.example`. Do lokalnego uruchomienia tworzenie pliku `.env` nie jest wymagane system obsługuje trzy tryby pracy:

- **Lokalny serwer SMTP  Mailpit (domyślnie w Docker Compose, `MAIL_ENABLED=true`):** aplikacja wysyła sformatowaną wiadomość HTML przez protokół SMTP do lokalnego kontenera **Mailpit**. Wszystkie potwierdzenia można od razu podejrzeć w przeglądarce pod adresem **http://localhost:8025**.
- **Tryb logowania w konsoli (`MAIL_ENABLED=false`):** wysyłkę SMTP można wyłączyć komendą `MAIL_ENABLED=false docker compose up`. Treść potwierdzenia trafi wtedy bezpośrednio do logów backendu (`docker compose logs -f backend`).
- **Zewnętrzny serwer SMTP (produkcja):** po utworzeniu pliku `.env` i ustawieniu zmiennych `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `SMTP_AUTH=true` oraz `SMTP_STARTTLS=true`, aplikacja wysyła wiadomości na prawdziwe skrzynki pasażerów.

# Architektura bazy danych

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

# Testy jednostkowe

Logika domenowa oraz serwisy zostały pokryte **36 testami jednostkowymi** napisanymi w **JUnit 5**, **Mockito** oraz **AssertJ**. Testy uruchamiają się w izolacji od bazy danych i serwera SMTP.

### Uruchomienie testów

### Uruchomienie testów

Wymaga lokalnej Javy 21:
```bash
cd backend
./gradlew test
```

Lub bez instalowania Javy (przez Docker, z głównego katalogu projektu):
```bash
docker run --rm -v "$PWD/backend:/app" -w /app eclipse-temurin:21-jdk ./gradlew test
```

### Zakres pokrycia testami

| Klasa testowa | Liczba testów | Zakres weryfikacji |
| :--- | :---: | :--- |
| **`SeatNumberTest`** | 5 | Normalizacja formatu miejsca (np. `" 12b "` → `"12B"`), odrzucanie niepoprawnych formatów oraz walidacja granic samolotu miejsc dla danego lotu. |
| **`FlightServiceTest`** | 9 | Normalizacja numeru lotu, blokada identycznego lotniska wylotu i przylotu, blokada daty w przeszłości, pobieranie zajętych miejsc (`CONFIRMED`) oraz blokada usunięcia lotu z przypisanymi rezerwacjami (`ConflictException`). |
| **`PassengerServiceTest`** | 8 | Normalizacja danych (imię, nazwisko, email, telefon), pilnowanie unikalności adresu email przy tworzeniu i edycji, obsługa braku zasobu (`ResourceNotFoundException`) oraz blokada usunięcia pasażera z rezerwacjami. |
| **`ReservationServiceTest`** | 11 | Tworzenie rezerwacji z dopasowaniem istniejącego pasażera i publikacją zdarzenia `ReservationCreatedEvent`, blokada rezerwacji na lot po wylocie oraz na zajęte miejsce, zmiana miejsca, anulowanie (`CANCELLED`), wyszukiwanie i usuwanie. |
| **`MailServiceTest`** | 3 | Wysyłka wiadomości HTML przy `MAIL_ENABLED=true` (weryfikacja nadawcy, odbiorcy i tematu), pomijanie wysyłki przy `MAIL_ENABLED=false` oraz odporność na błędy serwera SMTP (brak propagacji wyjątku). |

# Dokumentacja REST API

 Dokumentacja ze schematami DTO oraz możliwością testowania żądań dostępna jest pod adresem `/swagger-ui/index.html` (specyfikacja OpenAPI: `/v3/api-docs`).

### Loty (`/api/flights`)

| Metoda | Endpoint | Opis | Status |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/flights` | Pobiera listę wszystkich lotów | `200` |
| `GET` | `/api/flights/{id}` | Pobiera szczegóły wybranego lotu | `200` |
| `GET` | `/api/flights/{id}/occupied-seats` | Zwraca listę zajętych miejsc (CONFIRMED) dla danego lotu | `200` |
| `POST` | `/api/flights` | Dodaje nowy lot | `201` |
| `PUT` | `/api/flights/{id}` | Aktualizuje dane istniejącego lotu | `200` |
| `DELETE` | `/api/flights/{id}` | Usuwa lot (blokowane, jeśli posiada rezerwacje) | `204` |

### Pasażerowie (`/api/passengers`)

| Metoda | Endpoint | Opis | Status |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/passengers` | Pobiera listę wszystkich pasażerów | `200` |
| `GET` | `/api/passengers/{id}` | Pobiera dane pasażera po ID | `200` |
| `POST` | `/api/passengers` | Tworzy nowego pasażera (z normalizacją danych) | `201` |
| `PUT` | `/api/passengers/{id}` | Aktualizuje dane pasażera | `200` |
| `DELETE` | `/api/passengers/{id}` | Usuwa pasażera (blokowane, jeśli posiada rezerwacje) | `204` |

### Rezerwacje (`/api/reservations`)

| Metoda | Endpoint | Opis | Status |
| :--- | :--- | :--- | :---: |
| `GET` | `/api/reservations` | Pobiera listę wszystkich rezerwacji | `200` |
| `GET` | `/api/reservations/{id}` | Pobiera szczegóły rezerwacji po ID | `200` |
| `GET` | `/api/reservations/number/{reservationNumber}` | Wyszukuje rezerwację po numerze (np. `RES-...`) | `200` |
| `GET` | `/api/reservations/email/{email}` | Pobiera rezerwacje przypisane do adresu email pasażera | `200` |
| `POST` | `/api/reservations` | Tworzy rezerwację (*find-or-create* pasażera + event email) | `201` |
| `PATCH` | `/api/reservations/{id}/seat` | Zmienia przypisane miejsce w aktywnej rezerwacji | `200` |
| `PATCH` | `/api/reservations/{id}/cancel` | Anuluje rezerwację (status `CANCELLED`, zwalnia miejsce) | `200` |
| `DELETE` | `/api/reservations/{id}` | Usuwa rekord rezerwacji z bazy danych | `204` |

### Obsługa błędów (`GlobalExceptionHandler`)

Wszystkie błędy walidacji i reguł domenowych zwracane są w spójnym formacie JSON z odpowiednim kodem HTTP:

| Kod HTTP | Wyjątek / przyczyna | Przykłady |
| :---: | :--- | :--- |
| `400 Bad Request` | `MethodArgumentNotValidException`, `BusinessRuleException` | Błędny format danych wejściowych (@Valid), lot w przeszłości, miejsce poza siatką kabiny, identyczne lotnisko wylotu i przylotu |
| `404 Not Found` | `ResourceNotFoundException` | Brak lotu, pasażera lub rezerwacji o podanym ID / numerze / adresie email |
| `409 Conflict` | `ConflictException`, `DataIntegrityViolationException` | Miejsce jest już zajęte (w tym ochrona przed race condition), duplikat adresu email, próba usunięcia lotu lub pasażera z istniejącymi rezerwacjami |

> **Dwa endpointy `PATCH` zamiast `PUT` w rezerwacji?**  
> Modyfikacja rezerwacji została celowo ograniczona do operacji spójnych z logiką domenową: zmiany miejsca (`PATCH /{id}/seat`) oraz anulowania (`PATCH /{id}/cancel`). Kluczowe pola takie jak numer rezerwacji (`reservationNumber`), przypisany lot (`flightId`) czy pasażer (`passengerId`) są niezmienne po utworzeniu. Edycja danych osobowych pasażera odbywa się bezpośrednio przez `PUT /api/passengers/{id}`, a dzięki normalizacji bazy zmiany są automatycznie widoczne w powiązanych rezerwacjach.

# Warstwa frontendowa i podgląd aplikacji

Frontend powstał w **Angularze** (Standalone Components, Bootstrap 5) i jest serwowany przez **Nginx**, który pełni jednocześnie rolę reverse proxy dla `/api` oraz Swaggera.

* **Kontrakt z backendem:** interfejsy TypeScript (api.models.ts) oraz serwisy HTTP odwzorowują bezpośrednio struktury backendowych DTO (`FlightDto`, `PassengerDto`, `ReservationDto`).

* **Podział na dwa tryby pracy:**
  * **Strefa Pasażera:** przeglądanie dostępnych lotów, interaktywna mapa miejsc generowana dynamicznie na podstawie rowsCount × seatsPerRow oraz wyszukiwanie i zarządzanie rezerwacją (zmiana miejsca / anulowanie po numerze lub adresie email).
  * **Panel Administratora:** pełny CRUD dla lotów, pasażerów i rezerwacji.

### Zrzuty ekranu
#### Strefa Pasażera

| Interaktywna mapa miejsc | Zarządzanie rezerwacją (zmiana miejsca / anulowanie) |
| :---: | :---: |
| <img width="450" alt="Interaktywna mapa miejsc" src="https://github.com/user-attachments/assets/01cbb72f-7715-49ee-adb0-dd35725e1b8c" /> | <img width="450" alt="Zarządzanie rezerwacją" src="https://github.com/user-attachments/assets/8dede937-4f20-461f-a078-c06331e4bba4" /> |



<details>
<summary><strong>Panel Administratora rozwiń zrzuty ekranu (4 moduły)</strong></summary>

#### Ekran główny / Lista lotów
<img width="650" alt="Lista lotów" src="https://github.com/user-attachments/assets/321835fd-dd2e-46a4-bcaa-f239eb7345d8" />

#### Zarządzanie lotami (CRUD)
<img width="650" alt="Zarządzanie lotami" src="https://github.com/user-attachments/assets/cb92c931-ed4e-47bc-9a63-380c13f4e8f5" />

#### Zarządzanie pasażerami (CRUD)
<img width="650" alt="Zarządzanie pasażerami" src="https://github.com/user-attachments/assets/d2bc187b-f2b4-4866-878f-ccab32c30e95" />

#### Zarządzanie rezerwacjami
<img width="650" alt="Zarządzanie rezerwacjami" src="https://github.com/user-attachments/assets/a40f58ff-03b1-482d-a378-a283b92c1c25" />

</details>

## Realizacja wymagań zadania

| Wymaganie z treści zadania | Realizacja w projekcie | Kluczowe klasy |
| :--- | :--- | :--- |
| **CRUD dla lotów** (wylot, przylot, czas, numer, typ lotu, miejsca) | Pełny CRUD + walidacja trasy i daty. Zamiast jednego pola miejsca w locie zastosowałem znormalizowaną siatkę (`rowsCount × seatsPerRow`) oraz endpoint `/occupied-seats`. | `FlightController`, `FlightService`, `Flight`, `Airport` |
| **CRUD dla pasażerów** (imię, nazwisko, email, telefon) | Pełny CRUD z normalizacją danych (email małymi literami, czyszczenie numeru telefonu) i kontrolą unikalności emaila. | `PassengerController`, `PassengerService`, `Passenger` |
| **CRUD dla rezerwacji** (numer, lot, miejsce, dane pasażera, `departed`) | Tworzenie, odczyt (po ID, numerze `RES-...`, emailu), modyfikacja (`PATCH` na miejsce i anulowanie) oraz usuwanie. | `ReservationController`, `ReservationService`, `Reservation` |
| **Sprawdzanie zajętości miejsca** | Dwuwarstwowa ochrona: weryfikacja zajętości w serwisie + **Partial Unique Index** w PostgreSQL (`WHERE status = 'CONFIRMED'`). | `ReservationService`, `SeatNumber`, Liquibase |
| **Email po utworzeniu rezerwacji** | Asynchroniczna wysyłka biletu HTML/plain-text z numerem rezerwacji, numerem lotu, datą wylotu i miejscem po zatwierdzeniu transakcji. | `MailService`, `ReservationCreatedEvent` |
| **Walidacja i obsługa wyjątków** | Walidacja wejścia (`@Valid`), własne wyjątki domenowe i centralny handler zwracający spójny format `ProblemDetail`. | `GlobalExceptionHandler`, `FlightDto`, `PassengerDto`, `ReservationDto` |
| **Testy jednostkowe** | 36 izolowanych testów jednostkowych (JUnit 5, Mockito, AssertJ) uruchamianych komendą `./gradlew test`. | `ServiceTest`, `SeatNumberTest` |
| **Warstwa frontendowa i instrukcja** | Aplikacja Angular (Strefa Pasażera + Panel Admina) dodatkowo stworzona aby prościej było sprawdzić API z prosytym przyjemnym layoutem | `frontend/` |

---

## Architektura backendu i kluczowe mechaniki

Backend zbudowany jest w klasycznej architekturze warstwowej: **Controller → Service → Repository**, z wyraźnym rozdzieleniem modelu bazodanowego od kontraktu API.

* **Zagnieżdżone DTO jako `record` (`FlightDto`, `PassengerDto`, `ReservationDto`):**
  Encje JPA nigdy nie są zwracane bezpośrednio z kontrolerów. Kontrakty wejścia i wyjścia zgrupowano jako rekordy wewnątrz klas DTO (np. `ReservationDto.CreateRequest`, `ReservationDto.Response`), co utrzymuje porządek w pakiecie i jasno definiuje strukturę API.
* **Obiekt wartości `SeatNumber` oraz `enum Airport`:**
  Zamiast operować na surowych String-ach, numer miejsca jest parsowany i normalizowany przez rekord `SeatNumber` (np. `" 12b "` → `"12B"`), który pilnuje formatu oraz granic kabiny konkretnego lotu (`validateForFlight`). Lotniska modelowane są przez `enum Airport` (kod, miasto, nazwa, kraj), co eliminuje literówki i niespójność danych.
* **Własne wyjątki i `GlobalExceptionHandler`:**
  Logika biznesowa korzysta z trzech dedykowanych wyjątków: `ResourceNotFoundException` (`404`), `ConflictException` (`409`) oraz `BusinessRuleException` (`400`). Centralny `@RestControllerAdvice` mapuje je wraz z błędami `@Valid` i `DataIntegrityViolationException` na standardowy format odpowiedzi **`ProblemDetail`** (RFC 7807).
* **Asynchroniczna wysyłka emaili po commicie (`MailService`):**
  `ReservationService` nie wywołuje poczty bezpośrednio publikuje zdarzenie `ReservationCreatedEvent`. `MailService` nasłuchuje z użyciem `@Async` oraz `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`. Dzięki temu:
  * rollback transakcji nigdy nie wyśle fałszywego potwierdzenia,
  * błąd serwera SMTP nie blokuje odpowiedzi HTTP ani nie cofa zapisu rezerwacji,
* **Dopasowanie pasażera i ochrona danych:**
  Przy składaniu rezerwacji po znormalizowanym adresie email jeśli pasażer już istnieje, rezerwacja podpinana jest pod jego rekord bez duplikowania konta. Na publicznym formularzu celowo nie ma autouzupełniania danych po wpisaniu emaila, aby nie ujawniać danych osobowych osób trzecich na poziomie frontendu wiec jak ktos wpisze mail ktory już istenieje dane w rezerwacji będą tego pasażera nie pozwalamy miec 2 pasazerow/uztykowniko o jednym mailu.
* **Ochrona przed problemem N+1 (`JOIN FETCH`):**
  W `ReservationRepository` zapytania pobierające rezerwacje ze szczegółami lotu i pasażera (`findByIdWithDetails`, `findByReservationNumber`, `findAllByPassengerEmail`, `findAllWithDetails`) wykorzystują `JOIN FETCH`, dzięki czemu powiązane encje ładowane są jednym zapytaniem SQL unikamy znanego problemu N+1.


### Cykl życia rezerwacji (Diagram stanów)

```mermaid
stateDiagram-v2
    state "CONFIRMED (Aktywna)" as CONFIRMED
    state "CANCELLED (Anulowana)" as CANCELLED
    state "Po wylocie (departed = true)" as DEPARTED

    [*] --> CONFIRMED : POST /api/reservations (zapis + mail)
    CONFIRMED --> CONFIRMED : PATCH /{id}/seat [przed wylotem]
    CONFIRMED --> CANCELLED : PATCH /{id}/cancel [przed wylotem]
    CONFIRMED --> DEPARTED : when(now > departureTime)
    CONFIRMED --> [*] : DELETE /{id}
    CANCELLED --> [*] : DELETE /{id}
    DEPARTED --> [*] : DELETE /{id}

```
