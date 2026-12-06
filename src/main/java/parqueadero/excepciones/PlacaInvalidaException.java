package parqueadero.excepciones;

/** La placa no cumple el formato de su tipo de vehiculo. */
public class PlacaInvalidaException extends ParqueaderoException {

    public PlacaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
