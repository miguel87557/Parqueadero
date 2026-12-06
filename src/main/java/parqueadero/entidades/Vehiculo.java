package parqueadero.entidades;

import parqueadero.excepciones.PlacaInvalidaException;
import parqueadero.utilidades.PlacaUtil;

import java.util.regex.Pattern;

/**
 * Clase abstracta: un vehiculo tiene placa y puede ser electrico, pero cada tipo concreto
 * define su formato de placa, su tarifa y si aplica el convenio electrico.
 */
public abstract class Vehiculo implements Tarifable {

    private final String placa;
    private final boolean electrico;

    protected Vehiculo(String placaEscrita, boolean electricoSolicitado, Pattern formato)
            throws PlacaInvalidaException {
        String normalizada = PlacaUtil.normalizar(placaEscrita);
        if (!formato.matcher(normalizada).matches()) {
            throw new PlacaInvalidaException("La placa \"" + placaEscrita + "\" no es valida para "
                    + tipo().etiqueta().toLowerCase() + ". " + ayudaFormato());
        }
        this.placa = normalizada;
        // El convenio solo aplica a los tipos que lo aceptan (la camioneta electrica se cobra normal).
        this.electrico = electricoSolicitado && aceptaConvenioElectrico();
    }

    public abstract TipoVehiculo tipo();

    /** Texto que explica el formato esperado de la placa. */
    protected abstract String ayudaFormato();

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
        return tipo().etiqueta() + " " + placa + (electrico ? " (electrico)" : "");
    }
}
