package es.florida.biblioteca.modelo;

/** Cuenta de acceso. Nunca se serializa: las respuestas usan UsuarioRespuesta. */
public record Usuario(Integer id, String email, String passwordHash, Rol rol, Integer socioId) {
}
