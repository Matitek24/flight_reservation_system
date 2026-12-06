package admin.backend.model;

import lombok.Getter;

@Getter
public enum Airport {
    WAW("Warszawa", "Lotnisko Chopina", "Polska"),
    KRK("Kraków", "Balice", "Polska"),
    GDN("Gdańsk", "Rębiechowo", "Polska"),
    MUC("Monachium", "Franz Josef Strauss", "Niemcy"),
    FRA("Frankfurt", "Frankfurt Airport", "Niemcy"),
    LHR("Londyn", "Heathrow", "Wielka Brytania"),
    CDG("Paryż", "Charles de Gaulle", "Francja"),
    JFK("Nowy Jork", "John F. Kennedy", "USA");

    private final String city;
    private final String name;
    private final String country;

    Airport(String city, String name, String country) {
        this.city = city;
        this.name = name;
        this.country = country;
    }
}