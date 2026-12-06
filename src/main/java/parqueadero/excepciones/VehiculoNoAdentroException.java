package parqueadero.excepciones;

/** Se pide la salida o anulacion de una placa que no esta adentro. */
public class VehiculoNoAdentroException extends ParqueaderoException {

    public VehiculoNoAdentroException(String mensaje) {
        super(mensaje);
    }
}
