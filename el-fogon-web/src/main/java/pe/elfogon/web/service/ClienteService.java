package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Cliente;
import pe.elfogon.web.repository.ClienteRepository;

import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {

    private final ClienteRepository repo;

    public ClienteService(ClienteRepository repo) { this.repo = repo; }

    public List<Cliente> listar() { return repo.findAll(); }

    public Optional<Cliente> buscar(Integer id) { return repo.findById(id); }

    public Optional<Cliente> buscarPorCorreo(String correo) {
        if (correo == null || correo.isBlank()) return Optional.empty();
        return repo.findByCorreoIgnoreCase(correo.trim());
    }

    /**
     * Busca un cliente por correo o lo crea con los datos de contacto.
     * Se usa en pedidos web y reservas públicas.
     */
    @Transactional
    public Cliente buscarOCrear(String nombre, String correo, String telefono) {
        String correoLimpio = correo == null ? "" : correo.trim().toLowerCase();
        if (correoLimpio.isEmpty()) {
            throw new ReglaNegocioException("El correo es obligatorio.");
        }
        Optional<Cliente> existente = repo.findByCorreoIgnoreCase(correoLimpio);
        if (existente.isPresent()) {
            Cliente c = existente.get();
            boolean cambio = false;
            if ((c.getNombre() == null || c.getNombre().isBlank()) && nombre != null && !nombre.isBlank()) {
                c.setNombre(nombre.trim());
                cambio = true;
            }
            if ((c.getTelefono() == null || c.getTelefono().isBlank()) && telefono != null && !telefono.isBlank()) {
                c.setTelefono(telefono.trim());
                cambio = true;
            }
            if (cambio) c = repo.save(c);
            return c;
        }
        Cliente c = new Cliente();
        c.setNombre(nombre == null || nombre.isBlank() ? "Cliente" : nombre.trim());
        c.setCorreo(correoLimpio);
        if (telefono != null && !telefono.isBlank()) c.setTelefono(telefono.trim());
        return repo.save(c);
    }

    public boolean correoRepetido(Cliente c) {
        String correo = c.getCorreo() == null ? "" : c.getCorreo().trim();
        return c.getId() == null
                ? repo.existsByCorreoIgnoreCase(correo)
                : repo.existsByCorreoIgnoreCaseAndIdNot(correo, c.getId());
    }

    @Transactional
    public void guardar(Cliente c) {
        c.setNombre(c.getNombre().trim());
        c.setCorreo(c.getCorreo().trim().toLowerCase());
        if (c.getTelefono() != null && c.getTelefono().isBlank()) c.setTelefono(null);
        if (c.getId() != null) {
            // Conserva la contraseña heredada (ya no se usa) para no sobrescribirla con null.
            repo.findById(c.getId()).ifPresent(actual -> c.setContrasena(actual.getContrasena()));
        }
        repo.save(c);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
