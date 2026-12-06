package parqueadero.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import parqueadero.entities.CierreCaja;
import parqueadero.entities.TipoVehiculo;
import parqueadero.exceptions.EnergiaInvalidaException;
import parqueadero.exceptions.FechaInvalidaException;
import parqueadero.exceptions.PlacaInvalidaException;
import parqueadero.exceptions.SinCuposException;
import parqueadero.exceptions.VehiculoNoAdentroException;
import parqueadero.exceptions.VehiculoYaAdentroException;
import parqueadero.repositories.CierreArchivoRepository;
import parqueadero.repositories.BitacoraErroresRepository;
import parqueadero.repositories.TicketCsvRepository;
import parqueadero.utils.Fechas;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParqueaderoServiceTest {

    @TempDir
    Path carpeta;

    ParqueaderoService servicio;

    @BeforeEach
    void preparar() throws Exception {
        servicio = nuevoServicio();
    }

    private ParqueaderoService nuevoServicio() throws Exception {
        return new ParqueaderoServiceImpl(
                new TicketCsvRepository(carpeta, new BitacoraErroresRepository(carpeta)),
                new CierreArchivoRepository(carpeta), new CalculadoraTarifa());
    }

    private static LocalDateTime t(String texto) throws Exception {
        return Fechas.parsear(texto);
    }

    @Test
    void laPlacaSeNormaliza() throws Exception {
        servicio.registrarEntrada("abc-123", TipoVehiculo.CARRO, false, t("05/12/2026 08:00"));
        assertThrows(VehiculoYaAdentroException.class,
                () -> servicio.registrarEntrada("ABC 123", TipoVehiculo.CARRO, false, t("05/12/2026 08:05")));
    }

    @Test
    void formatosDePlacaPorTipo() {
        assertThrows(PlacaInvalidaException.class,
                () -> servicio.registrarEntrada("ABC12D", TipoVehiculo.CARRO, false, Fechas.ahora()));
        assertThrows(PlacaInvalidaException.class,
                () -> servicio.registrarEntrada("ABC123", TipoVehiculo.MOTO, false, Fechas.ahora()));
        assertThrows(PlacaInvalidaException.class,
                () -> servicio.registrarEntrada("ÑBC123", TipoVehiculo.CARRO, false, Fechas.ahora()));
    }

    @Test
    void cuposDeCarrosYMotos() throws Exception {
        for (int i = 0; i < 40; i++) {
            TipoVehiculo tipo = i % 2 == 0 ? TipoVehiculo.CARRO : TipoVehiculo.CAMIONETA;
            servicio.registrarEntrada(String.format("AAA%03d", i), tipo, false, t("05/12/2026 08:00"));
        }
        assertEquals(0, servicio.cuposLibresCarros());
        assertEquals(25, servicio.cuposLibresMotos());
        assertThrows(SinCuposException.class,
                () -> servicio.registrarEntrada("ZZZ999", TipoVehiculo.CARRO, false, t("05/12/2026 08:00")));
    }

    @Test
    void salidaCobraYLiberaElPuesto() throws Exception {
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, false, t("05/12/2026 07:30"));
        assertEquals(39, servicio.cuposLibresCarros());
        assertEquals(8400, servicio.registrarSalida("abc 123", t("05/12/2026 09:10"), "").total());
        assertEquals(40, servicio.cuposLibresCarros());
        // Puede volver a entrar.
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, false, t("05/12/2026 10:00"));
    }

    @Test
    void salidaDeQuienNoEstaAdentro() {
        assertThrows(VehiculoNoAdentroException.class,
                () -> servicio.registrarSalida("ABC123", Fechas.ahora(), ""));
    }

    @Test
    void nadieSaleAntesDeEntrar() throws Exception {
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, false, t("05/12/2026 07:30"));
        assertThrows(FechaInvalidaException.class,
                () -> servicio.registrarSalida("ABC123", t("05/12/2026 07:00"), ""));
    }

    @Test
    void kwhSoloParaElectricosYHastaOchenta() throws Exception {
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, false, t("05/12/2026 07:30"));
        servicio.registrarEntrada("XYZ12D", TipoVehiculo.MOTO, true, t("05/12/2026 07:30"));
        assertThrows(EnergiaInvalidaException.class,
                () -> servicio.registrarSalida("ABC123", t("05/12/2026 09:00"), "5"));
        assertThrows(EnergiaInvalidaException.class,
                () -> servicio.registrarSalida("XYZ12D", t("05/12/2026 09:00"), "80,1"));
        assertThrows(EnergiaInvalidaException.class,
                () -> servicio.registrarSalida("XYZ12D", t("05/12/2026 09:00"), "5.55"));
        servicio.registrarSalida("XYZ12D", t("05/12/2026 09:00"), "12,5"); // coma permitida
    }

    @Test
    void anularLiberaElPuestoYNoCuentaEnElCierre() throws Exception {
        servicio.registrarEntrada("JKL456", TipoVehiculo.CAMIONETA, false, t("04/12/2026 08:00"));
        servicio.anular("jkl-456", t("04/12/2026 08:05"));
        assertEquals(40, servicio.cuposLibresCarros());
        assertEquals(0, servicio.calcularCierre(LocalDate.of(2026, 12, 4)).cantidadTotal());
    }

    @Test
    void elCierreSeCuentaPorElDiaDeSalida() throws Exception {
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, false, t("04/12/2026 23:00"));
        servicio.registrarSalida("ABC123", t("05/12/2026 01:00"), "");
        servicio.registrarEntrada("XYZ12D", TipoVehiculo.MOTO, true, t("05/12/2026 10:00"));
        servicio.registrarSalida("XYZ12D", t("05/12/2026 12:00"), "10.0");

        CierreCaja del4 = servicio.calcularCierre(LocalDate.of(2026, 12, 4));
        CierreCaja del5 = servicio.calcularCierre(LocalDate.of(2026, 12, 5));
        assertEquals(0, del4.cantidadTotal());
        assertEquals(1, del5.carros().cantidad());
        assertEquals(1, del5.motos().cantidad());
        assertEquals(9000, del5.valorEnergia());

        Path archivo = servicio.generarCierre(LocalDate.of(2026, 12, 6)); // dia sin movimientos
        assertEquals("cierre_2026-12-06.txt", archivo.getFileName().toString());
        assertTrue(Files.readString(archivo).contains("TOTAL;0;0"));
        assertTrue(Files.readString(archivo).contains("ENERGIA;0.0;0"));
    }

    @Test
    void todoQuedaComoEstabaAlReabrir() throws Exception {
        servicio.registrarEntrada("ABC123", TipoVehiculo.CARRO, true, t("05/12/2026 07:30"));
        servicio.registrarEntrada("XYZ12D", TipoVehiculo.MOTO, true, t("05/12/2026 07:30"));
        servicio.registrarEntrada("JKL456", TipoVehiculo.CAMIONETA, true, t("05/12/2026 07:30"));

        ParqueaderoService otro = nuevoServicio();
        assertEquals(3, otro.vehiculosAdentro().size());
        assertEquals(38, otro.cuposLibresCarros());
        assertEquals(24, otro.cuposLibresMotos());
        assertTrue(otro.buscarAdentro("ABC123").orElseThrow().vehiculo().esElectrico());
        assertTrue(!otro.buscarAdentro("JKL456").orElseThrow().vehiculo().esElectrico());
    }

    @Test
    void alCargarSeDescartaUnaPlacaActivaRepetidaConSuLineaReal() throws Exception {
        Files.writeString(carpeta.resolve("tickets.csv"), TicketCsvRepository.ENCABEZADO + "\n"
                + "T-0001;ABC123;CARRO;N;05/12/2026 08:00;-;-;-;ACTIVO\n"
                + "# comentario\n"
                + "T-0002;abc-123;CARRO;N;05/12/2026 09:00;-;-;-;ACTIVO\n", java.nio.charset.StandardCharsets.UTF_8);

        ParqueaderoService reabierto = nuevoServicio();

        assertEquals(1, reabierto.vehiculosAdentro().size());
        assertEquals(1, reabierto.avisosDeInicio().size());
        String bitacora = Files.readString(carpeta.resolve("errores.log"), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(bitacora.contains("tickets.csv línea 4:"), bitacora);
    }
}
