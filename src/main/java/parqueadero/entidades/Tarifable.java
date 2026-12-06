package parqueadero.entidades;

/**
 * Contrato de todo lo que se puede cobrar por fracciones. La calculadora de tarifas
 * solo conoce esta interfaz, no los tipos concretos de vehiculo.
 */
public interface Tarifable {

    /** Pesos por cada fraccion de 15 minutos en horario de dia. */
    long valorFraccion();

    /** Maximo a cobrar por cada 24 horas contadas desde la entrada. */
    long maximoPor24Horas();
}
