package es.florida.biblioteca.dao.jdbc;

import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Usuario;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

@Repository
public class JdbcUsuarioDao implements UsuarioDao {

    private final JdbcClient jdbc;

    public JdbcUsuarioDao(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return jdbc.sql("SELECT id, email, password_hash, rol, socio_id FROM usuario WHERE email = :email")
                .param("email", normalizar(email))
                .query(this::mapear)
                .optional();
    }

    @Override
    public boolean existePorSocioId(int socioId) {
        return jdbc.sql("SELECT COUNT(*) FROM usuario WHERE socio_id = :socioId")
                .param("socioId", socioId)
                .query(Integer.class)
                .single() > 0;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        KeyHolder clave = new GeneratedKeyHolder();
        String email = normalizar(usuario.email());
        jdbc.sql("INSERT INTO usuario (email, password_hash, rol, socio_id) VALUES (:email, :hash, :rol, :socioId)")
                .param("email", email)
                .param("hash", usuario.passwordHash())
                .param("rol", usuario.rol().name())
                .param("socioId", usuario.socioId())
                .update(clave, "id");
        return new Usuario(clave.getKey().intValue(), email, usuario.passwordHash(), usuario.rol(), usuario.socioId());
    }

    private static String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private Usuario mapear(ResultSet rs, int fila) throws SQLException {
        return new Usuario(
                rs.getInt("id"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Rol.valueOf(rs.getString("rol")),
                rs.getObject("socio_id") != null ? rs.getInt("socio_id") : null
        );
    }
}
