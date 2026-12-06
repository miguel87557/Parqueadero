package parqueadero.excepciones;

/**
 * Raiz de todos los errores de negocio del parqueadero. Es una excepcion
 * verificada: la capa de vistas esta obligada a decidir como avisarle al usuario.
 */
public class ParqueaderoException extends Exception {

    public ParqueaderoException(String mensaje) {
        super(mensaje);
    }

    public ParqueaderoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
