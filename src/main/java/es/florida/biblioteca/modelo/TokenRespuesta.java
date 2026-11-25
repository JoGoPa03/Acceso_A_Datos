package es.florida.biblioteca.modelo;

public record TokenRespuesta(String token, String tipo, long expiraEnSegundos, Rol rol) {
}
