package es.florida.biblioteca.seguridad;

import es.florida.biblioteca.config.BibliotecaConfiguracion;
import es.florida.biblioteca.modelo.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class TokenServicio {

    private final JwtEncoder encoder;
    private final String emisor;
    private final Duration duracion;

    public TokenServicio(JwtEncoder encoder, JwtPropiedades propiedades, BibliotecaConfiguracion config) {
        this.encoder = encoder;
        this.emisor = emisor(config);
        this.duracion = Duration.ofMinutes(propiedades.minutos());
    }

    static String emisor(BibliotecaConfiguracion config) {
        return "biblioteca-" + config.getAlumno();
    }

    public String emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(emisor)
                .subject(usuario.email())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .claim("roles", List.of(usuario.rol().name()));
        if (usuario.socioId() != null) {
            claims.claim("socioId", usuario.socioId());
        }
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecera, claims.build())).getTokenValue();
    }

    public long duracionEnSegundos() {
        return duracion.toSeconds();
    }
}
