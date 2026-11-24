package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    public Optional<Cliente> autenticar(String correo, String contrasena) {
        if (correo == null || contrasena == null) return Optional.empty();
        return repo.findByCorreoIgnoreCase(correo.trim())
                .filter(c -> contrasena.equals(c.getContrasena()));
    }

    public boolean correoRepetido(Cliente c) {
        String correo = c.getCorreo().trim();
        return c.getId() == null
                ? repo.existsByCorreoIgnoreCase(correo)
                : repo.existsByCorreoIgnoreCaseAndIdNot(correo, c.getId());
    }

    @Transactional
    public void guardar(Cliente c) {
        c.setNombre(c.getNombre().trim());
        c.setCorreo(c.getCorreo().trim());
        if (c.getTelefono() != null && c.getTelefono().isBlank()) c.setTelefono(null);
        repo.save(c);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
