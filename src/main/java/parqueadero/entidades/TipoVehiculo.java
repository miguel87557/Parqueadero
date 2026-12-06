package parqueadero.entidades;

import parqueadero.excepciones.PlacaInvalidaException;

/** Tipos de vehiculo que entran al parqueadero y fabrica del objeto correspondiente. */
public enum TipoVehiculo {
    CARRO("Carro"),
    CAMIONETA("Camioneta"),
    MOTO("Moto");

    private final String etiqueta;

    TipoVehiculo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }

    /** Carros y camionetas comparten los 40 puestos de carro. */
    public boolean usaPuestoDeCarro() {
        return this != MOTO;
    }

    public boolean aceptaConvenioElectrico() {
        return this != CAMIONETA;
    }

    public Vehiculo crear(String placa, boolean electrico) throws PlacaInvalidaException {
        return switch (this) {
            case CARRO -> new Carro(placa, electrico);
            case CAMIONETA -> new Camioneta(placa, electrico);
            case MOTO -> new Moto(placa, electrico);
        };
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
