package parqueadero.excepciones;

/** Datos de entrada incompletos o inconsistentes. */
public class DatosInvalidosException extends ParqueaderoException {

    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
