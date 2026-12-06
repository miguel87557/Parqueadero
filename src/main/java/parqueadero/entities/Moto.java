package parqueadero.entities;

/** Moto: ocupa un puesto de moto y paga la tarifa más baja. */
public class Moto extends Vehiculo {

    public Moto(String placa, boolean electrico) {
        super(placa, electrico);
    }

    @Override
    public TipoVehiculo tipo() {
        return TipoVehiculo.MOTO;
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
