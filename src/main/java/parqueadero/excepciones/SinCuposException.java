package parqueadero.excepciones;

/** No quedan puestos libres para el tipo de vehiculo. */
public class SinCuposException extends ParqueaderoException {

    public SinCuposException(String mensaje) {
        super(mensaje);
    }
}
