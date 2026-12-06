package parqueadero.entidades;

import parqueadero.excepciones.PlacaInvalidaException;

/** Una camioneta es un carro grande: mismo puesto y misma placa, pero paga 25 % mas. */
public class Camioneta extends Carro {

    public Camioneta(String placa, boolean electrico) throws PlacaInvalidaException {
        super(placa, electrico);
    }

    @Override
    public TipoVehiculo tipo() {
        return TipoVehiculo.CAMIONETA;
    }

    /** El convenio electrico es solo para carros y motos. */
    @Override
    public boolean aceptaConvenioElectrico() {
        return false;
    }

    @Override
    public long valorFraccion() {
        return super.valorFraccion() * 125 / 100;
    }

    @Override
    public long maximoPor24Horas() {
        return 30_000;
    }
}
