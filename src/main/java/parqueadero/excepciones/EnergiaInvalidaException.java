package parqueadero.excepciones;

/** Los kWh no son validos (formato, rango o vehiculo no electrico). */
public class EnergiaInvalidaException extends ParqueaderoException {

    public EnergiaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
