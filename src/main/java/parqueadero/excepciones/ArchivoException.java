package parqueadero.excepciones;

/** No se pudo leer o escribir un archivo de datos. */
public class ArchivoException extends ParqueaderoException {

    public ArchivoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
