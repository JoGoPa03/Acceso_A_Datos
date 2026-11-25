package es.florida.biblioteca.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

/** Se valida al arrancar. El mensaje nunca incluye el valor del secreto. */
@ConfigurationProperties("biblioteca.jwt")
public record JwtPropiedades(String secreto, int minutos) {

    public JwtPropiedades {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("biblioteca.jwt.secreto debe tener al menos 32 bytes");
        }
        if (minutos < 1 || minutos > 1440) {
            throw new IllegalArgumentException("biblioteca.jwt.minutos debe estar entre 1 y 1440");
        }
    }

    @Override
    public String toString() {
        return "JwtPropiedades[secreto=***, minutos=" + minutos + "]";
    }
}
