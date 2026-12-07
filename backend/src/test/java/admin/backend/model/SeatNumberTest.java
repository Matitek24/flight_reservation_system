package admin.backend.model;

import admin.backend.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatNumberTest {

    @Test
    void parse_shouldNormalizeValidSeat() {
        SeatNumber seat = SeatNumber.parse("  12b  ");

        assertThat(seat.value()).isEqualTo("12B");
        assertThat(seat.row()).isEqualTo(12);
        assertThat(seat.column()).isEqualTo('B');
    }

    @Test
    void parse_shouldThrowBusinessRuleException_whenFormatIsInvalid() {
        List<String> invalidSeats = Arrays.asList(null, "", "   ", "0A", "-1A", "12", "A", "12AB", "100A", "12J");

        for (String invalidSeat : invalidSeats) {
            assertThatThrownBy(() -> SeatNumber.parse(invalidSeat))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }

    @Test
    void validateForFlight_shouldPass_whenSeatIsWithinBounds() {
        SeatNumber seat = SeatNumber.parse("20F");

        assertThatCode(() -> seat.validateForFlight(20, 6))
                .doesNotThrowAnyException();
    }

    @Test
    void validateForFlight_shouldThrowBusinessRuleException_whenRowExceedsLimit() {
        SeatNumber seat = SeatNumber.parse("21A");

        assertThatThrownBy(() -> seat.validateForFlight(20, 6))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void validateForFlight_shouldThrowBusinessRuleException_whenColumnExceedsLimit() {
        SeatNumber seat = SeatNumber.parse("5i");

        assertThatThrownBy(() -> seat.validateForFlight(20, 6))
                .isInstanceOf(BusinessRuleException.class);
    }
}