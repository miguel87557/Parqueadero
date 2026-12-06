package parqueadero.entidades;

import parqueadero.excepciones.PlacaInvalidaException;

import java.util.regex.Pattern;

/** Moto: tres letras, dos numeros y una letra al final (ABC12D). */
public class Moto extends Vehiculo {

    private static final Pattern FORMATO = Pattern.compile("[A-Z]{3}[0-9]{2}[A-Z]");

    public Moto(String placa, boolean electrico) throws PlacaInvalidaException {
        super(placa, electrico, FORMATO);
    }

    @Override
    public TipoVehiculo tipo() {
        return TipoVehiculo.MOTO;
    }

    @Override
    protected String ayudaFormato() {
        return "Debe tener tres letras, dos numeros y una letra, por ejemplo ABC12D.";
    }

    @Override
    public boolean aceptaConvenioElectrico() {
        return true;
    }

    @Override
    public long valorFraccion() {
        return 600;
    }

    @Override
    public long maximoPor24Horas() {
        return 10_000;
    }
}
