package parqueadero.entities;

/**
 * Clase abstracta: un vehículo tiene placa y puede ser eléctrico, pero cada tipo concreto
 * define su tarifa y si aplica el convenio eléctrico.
 */
public abstract class Vehiculo implements Tarifable {

    private final String placa;
    private final boolean electrico;

    protected Vehiculo(String placa, boolean electricoSolicitado) {
        this.placa = placa;
        // El convenio solo aplica a los tipos que lo aceptan (la camioneta eléctrica se cobra normal).
        this.electrico = electricoSolicitado && aceptaConvenioElectrico();
    }

    public abstract TipoVehiculo tipo();

    /** Debe devolver siempre el mismo valor (se consulta desde el constructor). */
    public abstract boolean aceptaConvenioElectrico();

    public String placa() {
        return placa;
    }

    public boolean esElectrico() {
        return electrico;
    }

    @Override
    public String toString() {
        return tipo().etiqueta() + " " + placa + (electrico ? " (eléctrico)" : "");
    }
}
