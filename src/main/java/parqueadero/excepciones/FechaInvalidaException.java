package parqueadero.excepciones;

/** Fecha u hora mal escrita, o salida anterior a la entrada. */
public class FechaInvalidaException extends ParqueaderoException {

    public FechaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
