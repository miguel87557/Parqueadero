package parqueadero.entities;

import java.util.regex.Pattern;

/** Tipos de vehículo que entran al parqueadero, con su formato de placa y la fábrica del objeto. */
public enum TipoVehiculo {
    CARRO("Carro", "[A-Z]{3}[0-9]{3}", "Debe tener tres letras y tres números, por ejemplo ABC123."),
    CAMIONETA("Camioneta", "[A-Z]{3}[0-9]{3}", "Debe tener tres letras y tres números, por ejemplo ABC123."),
    MOTO("Moto", "[A-Z]{3}[0-9]{2}[A-Z]", "Debe tener tres letras, dos números y una letra, por ejemplo ABC12D.");

    private final String etiqueta;
    private final Pattern formatoPlaca;
    private final String ayudaPlaca;

    TipoVehiculo(String etiqueta, String formatoPlaca, String ayudaPlaca) {
        this.etiqueta = etiqueta;
        this.formatoPlaca = Pattern.compile(formatoPlaca);
        this.ayudaPlaca = ayudaPlaca;
    }

    public String etiqueta() {
        return etiqueta;
    }

    /** Formato que debe cumplir una placa ya normalizada (mayúsculas, sin espacios ni guiones). */
    public Pattern formatoPlaca() {
        return formatoPlaca;
    }

    public String ayudaPlaca() {
        return ayudaPlaca;
    }

    /** Carros y camionetas comparten los 40 puestos de carro. */
    public boolean usaPuestoDeCarro() {
        return this != MOTO;
    }

    public boolean aceptaConvenioElectrico() {
        return this != CAMIONETA;
    }

    /** Crea el vehículo de este tipo. La placa debe venir ya normalizada y validada. */
    public Vehiculo crear(String placa, boolean electrico) {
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
