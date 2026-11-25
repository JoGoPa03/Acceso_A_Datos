package es.florida.biblioteca.modelo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CredencialesPeticion(
        @NotBlank(message = "El email es obligatorio")
        @Size(max = 160, message = "El email no puede superar los 160 caracteres") String email,
        @NotBlank(message = "La contraseña es obligatoria") String password) {

    @Override
    public String toString() {
        return "CredencialesPeticion[email=" + email + ", password=***]";
    }
}
