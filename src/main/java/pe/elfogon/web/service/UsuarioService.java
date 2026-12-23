package pe.elfogon.web.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.form.UsuarioForm;
import pe.elfogon.web.model.Rol;
import pe.elfogon.web.model.Usuario;
import pe.elfogon.web.repository.UsuarioRepository;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public List<Usuario> listar() { return repo.findAll(); }

    public Optional<Usuario> buscar(Integer id) { return repo.findById(id); }

    public boolean correoRepetido(UsuarioForm f) {
        String correo = f.getCorreo() == null ? "" : f.getCorreo().trim();
        return f.getId() == null
                ? repo.existsByCorreoIgnoreCase(correo)
                : repo.existsByCorreoIgnoreCaseAndIdNot(correo, f.getId());
    }

    public UsuarioForm aFormulario(Usuario u) {
        UsuarioForm f = new UsuarioForm();
        f.setId(u.getId());
        f.setNombre(u.getNombre());
        f.setCorreo(u.getCorreo());
        f.setRol(u.getRol());
        f.setActivo(u.isActivo());
        return f;
    }

    @Transactional
    public Usuario guardar(UsuarioForm f, Usuario actual) {
        String correo = f.getCorreo() == null ? "" : f.getCorreo().trim().toLowerCase();
        if (correoRepetido(f)) {
            throw new ReglaNegocioException("Ya existe un usuario con ese correo.");
        }
        Usuario u;
        if (f.getId() == null) {
            if (f.getContrasena() == null || f.getContrasena().isBlank()) {
                throw new ReglaNegocioException("La contraseña es obligatoria para un usuario nuevo.");
            }
            u = new Usuario();
        } else {
            u = repo.findById(f.getId()).orElseThrow(() -> new ReglaNegocioException("El usuario no existe."));
            boolean esElMismo = actual != null && actual.getId().equals(u.getId());
            if (esElMismo && (!f.isActivo() || f.getRol() != Rol.ADMIN)) {
                throw new ReglaNegocioException("No puedes quitarte el rol de administrador ni desactivar tu propia cuenta.");
            }
            if (u.getRol() == Rol.ADMIN && (f.getRol() != Rol.ADMIN || !f.isActivo())
                    && repo.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
                throw new ReglaNegocioException("Debe existir al menos un administrador activo.");
            }
        }
        u.setNombre(f.getNombre().trim());
        u.setCorreo(correo);
        u.setRol(f.getRol());
        u.setActivo(f.isActivo());
        if (f.getContrasena() != null && !f.getContrasena().isBlank()) {
            u.setContrasena(encoder.encode(f.getContrasena()));
        }
        return repo.save(u);
    }

    @Transactional
    public void eliminar(Integer id, Usuario actual) {
        Usuario u = repo.findById(id).orElseThrow(() -> new ReglaNegocioException("El usuario no existe."));
        if (actual != null && actual.getId().equals(id)) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta.");
        }
        if (u.getRol() == Rol.ADMIN && repo.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new ReglaNegocioException("Debe existir al menos un administrador activo.");
        }
        // Si tiene pagos o comprobantes asociados, se desactiva en lugar de borrar.
        u.setActivo(false);
        repo.save(u);
    }

    @Transactional
    public void cambiarContrasena(Integer idUsuario, String actual, String nueva, String confirmacion) {
        Usuario u = repo.findById(idUsuario).orElseThrow(() -> new ReglaNegocioException("El usuario no existe."));
        if (actual == null || !encoder.matches(actual, u.getContrasena())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < 6) {
            throw new ReglaNegocioException("La nueva contraseña debe tener al menos 6 caracteres.");
        }
        if (!nueva.equals(confirmacion)) {
            throw new ReglaNegocioException("La confirmación no coincide con la nueva contraseña.");
        }
        u.setContrasena(encoder.encode(nueva));
        repo.save(u);
    }

    public boolean esUltimoAdminActivo(Usuario u) {
        return u.getRol() == Rol.ADMIN && u.isActivo() && repo.countByRolAndActivoTrue(Rol.ADMIN) <= 1;
    }
}
