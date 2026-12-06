package parqueadero.excepciones;

/** Se intenta registrar la entrada de un vehiculo que todavia esta adentro. */
public class VehiculoYaAdentroException extends ParqueaderoException {

    public VehiculoYaAdentroException(String mensaje) {
        super(mensaje);
    }
}
