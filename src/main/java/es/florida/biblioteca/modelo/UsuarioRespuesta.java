package es.florida.biblioteca.modelo;

public record UsuarioRespuesta(Integer id, String email, Rol rol, Integer socioId) {

    public static UsuarioRespuesta de(Usuario u) {
        return new UsuarioRespuesta(u.id(), u.email(), u.rol(), u.socioId());
    }
}
