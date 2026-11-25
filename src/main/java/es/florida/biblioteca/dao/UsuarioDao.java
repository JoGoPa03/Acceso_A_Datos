package es.florida.biblioteca.dao;

import es.florida.biblioteca.modelo.Usuario;
import java.util.Optional;

public interface UsuarioDao {
    Optional<Usuario> buscarPorEmail(String email);
    boolean existePorSocioId(int socioId);
    Usuario guardar(Usuario usuario);
}
