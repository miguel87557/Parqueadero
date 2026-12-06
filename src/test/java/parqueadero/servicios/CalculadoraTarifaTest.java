package parqueadero.servicios;

import org.junit.jupiter.api.Test;
import parqueadero.entidades.Cuenta;
import parqueadero.entidades.TipoVehiculo;
import parqueadero.entidades.Vehiculo;
import parqueadero.utilidades.Fechas;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculadoraTarifaTest {

    private final CalculadoraTarifa calculadora = new CalculadoraTarifa();

    private Cuenta cobrar(TipoVehiculo tipo, String placa, boolean electrico, String ingreso, String salida,
                          String kwh) throws Exception {
        Vehiculo v = tipo.crear(placa, electrico);
        return calculadora.calcular(v, Fechas.parsear(ingreso), Fechas.parsear(salida), new BigDecimal(kwh));
    }

    @Test
    void diezMinutosSonGratis() throws Exception {
        assertEquals(0, cobrar(TipoVehiculo.CARRO, "ABC123", false,
                "05/12/2026 07:00", "05/12/2026 07:10", "0.0").total());
    }

    @Test
    void pasarseDeDiezMinutosCobraTodoElTiempo() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.CARRO, "ABC123", false, "05/12/2026 07:00", "05/12/2026 07:11", "0.0");
        assertEquals(1, c.fracciones());
        assertEquals(1200, c.total());
    }

    @Test
    void carroSieteFracciones() throws Exception {
        assertEquals(8400, cobrar(TipoVehiculo.CARRO, "ABC123", false,
                "05/12/2026 07:30", "05/12/2026 09:10", "0.0").total());
    }

    @Test
    void motoCruzandoLaNoche() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.MOTO, "ABC12D", false, "05/12/2026 21:50", "05/12/2026 22:20", "0.0");
        assertEquals(2, c.fracciones());
        assertEquals(1, c.fraccionesNocturnas());
        assertEquals(1320, c.parqueo());
        assertEquals(1350, c.total());
    }

    @Test
    void carroElectricoConEnergia() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.CARRO, "ABC123", true, "05/12/2026 10:00", "05/12/2026 12:15", "12.5");
        assertEquals(10800, c.parqueo());
        assertEquals(5400, c.descuento());
        assertEquals(11250, c.energia());
        assertEquals(16650, c.total());
    }

    @Test
    void camionetaPagaVeinticincoPorCientoMas() throws Exception {
        assertEquals(1500, cobrar(TipoVehiculo.CAMIONETA, "ABC123", false,
                "05/12/2026 10:00", "05/12/2026 10:15", "0.0").total());
    }

    @Test
    void camionetaElectricaSeCobraComoNormal() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.CAMIONETA, "ABC123", true, "05/12/2026 10:00", "05/12/2026 11:00", "0.0");
        assertEquals(0, c.descuento());
        assertEquals(6000, c.total());
    }

    @Test
    void elMaximoSeAplicaCada24Horas() throws Exception {
        // Un carro 48 h exactas: dos bloques, cada uno topado en 25.000.
        Cuenta c = cobrar(TipoVehiculo.CARRO, "ABC123", false, "05/12/2026 10:00", "07/12/2026 10:00", "0.0");
        assertEquals(50000, c.total());
        // 30 h: un bloque topado + 6 h de 24 fracciones en el segundo bloque.
        Cuenta d = cobrar(TipoVehiculo.CARRO, "ABC123", false, "05/12/2026 10:00", "06/12/2026 16:00", "0.0");
        assertEquals(25000 + 24 * 1200, d.parqueo());
    }

    @Test
    void elDescuentoElectricoVaDespuesDelMaximo() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.MOTO, "ABC12D", true, "05/12/2026 10:00", "06/12/2026 09:45", "0.0");
        assertEquals(10000, c.parqueo());
        assertEquals(5000, c.total());
    }

    @Test
    void elRedondeoSubeAMultiplosDeCincuenta() throws Exception {
        // 2 fracciones de moto en la noche: 720 * 2 = 1440 -> 1450.
        assertEquals(1450, cobrar(TipoVehiculo.MOTO, "ABC12D", false,
                "05/12/2026 23:00", "05/12/2026 23:30", "0.0").total());
    }

    @Test
    void laFraccionNocturnaTerminaALas559() throws Exception {
        Cuenta c = cobrar(TipoVehiculo.CARRO, "ABC123", false, "05/12/2026 05:50", "05/12/2026 06:20", "0.0");
        assertEquals(1, c.fraccionesNocturnas()); // 5:50 es noche, 6:05 es dia
    }
}
