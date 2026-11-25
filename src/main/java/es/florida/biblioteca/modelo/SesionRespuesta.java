package es.florida.biblioteca.modelo;

import java.time.Instant;

public record SesionRespuesta(String email, Rol rol, Integer socioId, String emisor, Instant expira) {
}
