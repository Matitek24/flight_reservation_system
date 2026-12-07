package admin.backend.model;

import admin.backend.exception.BusinessRuleException;

public record SeatNumber(int row, char column) {

    public static SeatNumber parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Numer miejsca nie może być pusty");
        }

        String clean = raw.trim().toUpperCase();
        if (!clean.matches("^[1-9][0-9]?[A-I]$")) {
            throw new IllegalArgumentException("Niepoprawny format miejsca: " + raw);
        }

        int lastIndex = clean.length() - 1;
        int row = Integer.parseInt(clean.substring(0, lastIndex));
        char column = clean.charAt(lastIndex);

        return new SeatNumber(row, column);
    }

    public void validateForFlight(int rowsCount, int seatsPerRow) {
        char maxColumn = (char) ('A' + seatsPerRow - 1);

        if (row < 1 || row > rowsCount || column < 'A' || column > maxColumn) {
            throw new BusinessRuleException(
                    "Miejsce " + value() + " nie istnieje w tym locie (dozwolone: 1-"
                            + rowsCount + ", A-" + maxColumn + ")"
            );
        }
    }

    public String value() {
        return row + "" + column;
    }
}