package es.florida.biblioteca.web;

import es.florida.biblioteca.modelo.CredencialesPeticion;
import es.florida.biblioteca.modelo.SesionRespuesta;
import es.florida.biblioteca.modelo.TokenRespuesta;
import es.florida.biblioteca.modelo.Usuario;
import es.florida.biblioteca.modelo.UsuarioRespuesta;
import es.florida.biblioteca.seguridad.TokenServicio;
import es.florida.biblioteca.seguridad.UsuarioActual;
import es.florida.biblioteca.servicio.UsuarioServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthControlador {

    private final UsuarioServicio usuarioServicio;
    private final TokenServicio tokenServicio;

    public AuthControlador(UsuarioServicio usuarioServicio, TokenServicio tokenServicio) {
        this.usuarioServicio = usuarioServicio;
        this.tokenServicio = tokenServicio;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioRespuesta registro(@Valid @RequestBody CredencialesPeticion peticion) {
        return UsuarioRespuesta.de(usuarioServicio.registrar(peticion.email(), peticion.password()));
    }

    @PostMapping("/login")
    public TokenRespuesta login(@Valid @RequestBody CredencialesPeticion peticion) {
        Usuario usuario = usuarioServicio.autenticar(peticion.email(), peticion.password());
        return new TokenRespuesta(tokenServicio.emitir(usuario), "Bearer",
                tokenServicio.duracionEnSegundos(), usuario.rol());
    }

    @GetMapping("/yo")
    public SesionRespuesta yo(@AuthenticationPrincipal Jwt jwt) {
        UsuarioActual actual = UsuarioActual.desde(jwt);
        return new SesionRespuesta(actual.email(), actual.rol(), actual.socioId(),
                jwt.getClaimAsString("iss"), jwt.getExpiresAt());
    }
}
