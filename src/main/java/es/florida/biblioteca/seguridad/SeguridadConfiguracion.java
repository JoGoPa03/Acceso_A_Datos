package es.florida.biblioteca.seguridad;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SeguridadConfiguracion {

    @Bean
    SecurityFilterChain cadena(HttpSecurity http,
                               @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        // Los errores de la cadena acaban en ManejadorErroresGlobal, con el formato común
        AuthenticationEntryPoint sinAutenticar = (req, res, ex) -> resolver.resolveException(req, res, null, ex);
        AccessDeniedHandler sinPermiso = (req, res, ex) -> resolver.resolveException(req, res, null, ex);

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Gana la primera regla que coincide: de lo concreto a lo general
                .authorizeHttpRequests(reglas -> reglas
                        .requestMatchers(HttpMethod.GET, "/api/estado").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/autores/**", "/api/libros/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/informes/mas-prestados").permitAll() // variante 1
                        .requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/yo").authenticated()
                        // Rol suficiente aquí; si el objeto es propio lo comprueba el servicio
                        .requestMatchers(HttpMethod.GET, "/api/socios/{id}", "/api/socios/{id}/prestamos").hasAnyRole("SOCIO", "BIBLIOTECARIO")
                        .requestMatchers(HttpMethod.GET, "/api/prestamos/{id}").hasAnyRole("SOCIO", "BIBLIOTECARIO")
                        .requestMatchers(HttpMethod.POST, "/api/prestamos").hasAnyRole("SOCIO", "BIBLIOTECARIO")
                        // El resto (catálogo, socios, listados, devoluciones y rutas futuras), cerrado por defecto
                        .anyRequest().hasRole("BIBLIOTECARIO"))
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles()))
                        .authenticationEntryPoint(sinAutenticar)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(sinAutenticar)
                        .accessDeniedHandler(sinPermiso))
                .build();
    }

    private static JwtAuthenticationConverter convertidorDeRoles() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("roles");
        autoridades.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(autoridades);
        return convertidor;
    }
}
