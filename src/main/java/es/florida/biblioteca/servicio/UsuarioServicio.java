package es.florida.biblioteca.servicio;

import es.florida.biblioteca.dao.SocioDao;
import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.excepcion.ConflictoException;
import es.florida.biblioteca.excepcion.CredencialesIncorrectasException;
import es.florida.biblioteca.excepcion.PeticionIncorrectaException;
import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Socio;
import es.florida.biblioteca.modelo.Usuario;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class UsuarioServicio {

    private static final int LONGITUD_MINIMA = 8;
    private static final int BYTES_MAXIMOS = 72; // límite de BCrypt

    private final UsuarioDao usuarioDao;
    private final SocioDao socioDao;
    private final PasswordEncoder passwordEncoder;
    private final String hashFicticio;

    public UsuarioServicio(UsuarioDao usuarioDao, SocioDao socioDao, PasswordEncoder passwordEncoder) {
        this.usuarioDao = usuarioDao;
        this.socioDao = socioDao;
        this.passwordEncoder = passwordEncoder;
        this.hashFicticio = passwordEncoder.encode("cuenta-inexistente");
    }

    public Usuario registrar(String email, String password) {
        validarPolitica(password);
        Socio socio = socioDao.buscarPorEmail(email)
                .orElseThrow(() -> new PeticionIncorrectaException("El email no corresponde a ningún socio"));
        if (usuarioDao.existePorSocioId(socio.getId())) {
            throw new ConflictoException("El socio ya tiene cuenta");
        }
        try {
            return usuarioDao.guardar(new Usuario(null, socio.getEmail(), passwordEncoder.encode(password),
                    Rol.SOCIO, socio.getId()));
        } catch (DuplicateKeyException e) {
            // Dos registros simultáneos: decide la restricción UNIQUE
            throw new ConflictoException("El socio ya tiene cuenta");
        }
    }

    /** El mismo error y un coste similar exista o no el email: siempre se compara un hash. */
    public Usuario autenticar(String email, String password) {
        Usuario usuario = usuarioDao.buscarPorEmail(email).orElse(null);
        String hash = usuario != null ? usuario.passwordHash() : hashFicticio;
        boolean coincide = passwordEncoder.matches(password, hash);
        if (usuario == null || !coincide) {
            throw new CredencialesIncorrectasException();
        }
        return usuario;
    }

    /** Política de la variante 1: al menos 8 caracteres y algún dígito. */
    private void validarPolitica(String password) {
        if (password.length() < LONGITUD_MINIMA || password.chars().noneMatch(Character::isDigit)) {
            throw new PeticionIncorrectaException(
                    "La contraseña debe tener al menos " + LONGITUD_MINIMA + " caracteres y algún dígito");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS) {
            throw new PeticionIncorrectaException("La contraseña no puede superar los " + BYTES_MAXIMOS + " bytes");
        }
    }
}
