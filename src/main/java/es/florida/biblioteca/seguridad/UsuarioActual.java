package es.florida.biblioteca.seguridad;

import es.florida.biblioteca.excepcion.AccesoDenegadoException;
import es.florida.biblioteca.modelo.Rol;
import org.springframework.security.oauth2.jwt.Jwt;

/** Quién hace la petición, según su token ya verificado. */
public record UsuarioActual(String email, Rol rol, Integer socioId) {

    public static UsuarioActual desde(Jwt jwt) {
        // Los números del JWT llegan como Long
        Number socioId = jwt.getClaim("socioId");
        return new UsuarioActual(
                jwt.getSubject(),
                Rol.valueOf(jwt.getClaimAsStringList("roles").getFirst()),
                socioId != null ? socioId.intValue() : null);
    }

    public void exigirAccesoASocio(int idSocio) {
        if (rol != Rol.BIBLIOTECARIO && (socioId == null || socioId != idSocio)) {
            throw new AccesoDenegadoException("No puedes acceder a los datos de otro socio");
        }
    }
}
