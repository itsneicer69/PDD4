package supermaxi;

// Se lanza cuando otro usuario modificó el registro antes que nosotros
public class ConflictoConcurrenciaException extends RuntimeException {

    public ConflictoConcurrenciaException(String mensaje) {
        super(mensaje);
    }
}
