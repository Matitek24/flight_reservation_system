package admin.backend.dto;

import admin.backend.model.Airport;

public record AirportDto(
        String code,
        String city,
        String name,
        String country
) {
    public static AirportDto from(Airport airport) {
        return new AirportDto(
                airport.name(),
                airport.getCity(),
                airport.getName(),
                airport.getCountry()
        );
    }
}