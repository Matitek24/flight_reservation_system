package admin.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PassengerDto {

    private PassengerDto() {
    }

    public record Request(
            @NotBlank(message = "Imię jest wymagane")
            @Size(max = 100)
            String firstName,

            @NotBlank(message = "Nazwisko jest wymagane")
            @Size(max = 100)
            String lastName,

            @NotBlank(message = "Adres email jest wymagany")
            @Email(message = "Niepoprawny format adresu email")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Numer telefonu jest wymagany")
            @Pattern(
                    regexp = "^\\+?[0-9][0-9\\s-]{7,18}[0-9]$",
                    message = "Niepoprawny format numeru telefonu (np. +48 123 456 789)"
            )
            String phoneNumber
    ) {}

    public record Response(
            Long id,
            String firstName,
            String lastName,
            String email,
            String phoneNumber
    ) {}
}