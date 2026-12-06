package parqueadero.entidades;

import parqueadero.excepciones.PlacaInvalidaException;

import java.util.regex.Pattern;

/** Carro: tres letras y tres números. */
public class Carro extends Vehiculo {

    static final Pattern FORMATO = Pattern.compile("[A-Z]{3}[0-9]{3}");

    public Carro(String placa, boolean electrico) throws PlacaInvalidaException {
        super(placa, electrico, FORMATO);
    }

    @Override
    public TipoVehiculo tipo() {
        return TipoVehiculo.CARRO;
    }

    @Override
    protected String ayudaFormato() {
        return "Debe tener tres letras y tres números, por ejemplo ABC123.";
    }

    @Override
    public boolean aceptaConvenioElectrico() {
        return true;
    }

    @Override
    public long valorFraccion() {
        return 1200;
    }

    @Override
    public long maximoPor24Horas() {
        return 25_000;
    }
}
