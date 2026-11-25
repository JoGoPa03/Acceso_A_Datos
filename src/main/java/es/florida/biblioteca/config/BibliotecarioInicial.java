package es.florida.biblioteca.config;

import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea la cuenta del bibliotecario en el primer arranque; en los siguientes no hace nada. */
@Component
public class BibliotecarioInicial implements ApplicationRunner {

    private final UsuarioDao usuarioDao;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public BibliotecarioInicial(UsuarioDao usuarioDao, PasswordEncoder passwordEncoder,
                                @Value("${biblioteca.bibliotecario.email}") String email,
                                @Value("${biblioteca.bibliotecario.password}") String password) {
        if (password.isBlank()) {
            throw new IllegalArgumentException("biblioteca.bibliotecario.password no puede estar vacía");
        }
        this.usuarioDao = usuarioDao;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioDao.buscarPorEmail(email).isEmpty()) {
            usuarioDao.guardar(new Usuario(null, email, passwordEncoder.encode(password), Rol.BIBLIOTECARIO, null));
        }
    }
}
