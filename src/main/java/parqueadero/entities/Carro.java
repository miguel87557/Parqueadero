package parqueadero.entities;

/** Carro: ocupa un puesto de carro y paga la tarifa base. */
public class Carro extends Vehiculo {

    public Carro(String placa, boolean electrico) {
        super(placa, electrico);
    }

    @Override
    public TipoVehiculo tipo() {
        return TipoVehiculo.CARRO;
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
