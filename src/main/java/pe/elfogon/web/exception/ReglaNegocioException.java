package pe.elfogon.web.exception;

/** Error de regla de negocio con un mensaje pensado para mostrarse al usuario. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String message) {
        super(message);
    }
}
