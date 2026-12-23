package com.audionovelashero.api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "El nombre de usuario es obligatorio.")
        @Pattern(
                regexp = "^[a-zA-Z0-9_.-]{3,24}$",
                message = "El nombre de usuario debe tener entre 3 y 24 caracteres válidos (letras, números, _, . o -)."
        )
        String username,

        @Size(max = 100, message = "El nombre visible no puede superar los 100 caracteres.")
        String displayName,

        @Email(message = "El correo electrónico no tiene un formato válido.")
        @Size(max = 255, message = "El correo electrónico no puede superar los 255 caracteres.")
        String email,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
        String password
) {
}
