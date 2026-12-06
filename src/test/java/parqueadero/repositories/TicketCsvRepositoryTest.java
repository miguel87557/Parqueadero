package parqueadero.repositories;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketCsvRepositoryTest {

    @TempDir
    Path carpeta;

    private TicketCsvRepository repo() {
        return new TicketCsvRepository(carpeta, new BitacoraErroresRepository(carpeta));
    }

    @Test
    void creaLaCarpetaYElArchivo() throws Exception {
        Path datos = carpeta.resolve("nueva");
        new TicketCsvRepository(datos, new BitacoraErroresRepository(datos)).cargar();
        assertEquals(TicketCsvRepository.ENCABEZADO, Files.readAllLines(datos.resolve("tickets.csv")).get(0));
    }

    @Test
    void ignoraComentariosYVaciosYRegistraLineasDanadasConSuNumeroReal() throws Exception {
        String contenido = "# comentario antes del encabezado\n"
                + "\n"
                + TicketCsvRepository.ENCABEZADO + "\n"
                + "T-0001;ABC123;CARRO;N;04/12/2026 07:30;04/12/2026 09:10;0.0;8400;CERRADO\n"
                + "# otro comentario\n"
                + "esto no es una linea valida\n"
                + "T-0002;XYZ12D;MOTO;S;04/12/2026 23:00;-;-;-;ACTIVO\n"
                + "T-0003;JKL456;CAMIONETA;N;04/12/2026 08:00;04/12/2026 08:05;0.0;0;ANULADO\n";
        Files.writeString(carpeta.resolve("tickets.csv"), contenido, StandardCharsets.UTF_8);

        ResultadoCarga r = repo().cargar();

        assertEquals(3, r.tickets().size());
        assertEquals(1, r.descartadas());
        String log = Files.readString(carpeta.resolve("errores.log"), StandardCharsets.UTF_8);
        assertTrue(log.contains("tickets.csv línea 6:"), log);
    }

    @Test
    void encabezadoDistintoRenombraElArchivo() throws Exception {
        Files.writeString(carpeta.resolve("tickets.csv"), "A;B;C\nT-0007;x\n", StandardCharsets.UTF_8);
        TicketCsvRepository repo = repo();

        ResultadoCarga r = repo.cargar();

        assertEquals(1, r.avisos().size());
        assertEquals(0, r.tickets().size());
        try (Stream<Path> archivos = Files.list(carpeta)) {
            assertTrue(archivos.anyMatch(p -> p.getFileName().toString().startsWith("tickets_invalido_")));
        }
        assertEquals(TicketCsvRepository.ENCABEZADO, Files.readAllLines(carpeta.resolve("tickets.csv")).get(0));
        assertEquals("T-0008", repo.siguienteId()); // el T-0007 del archivo viejo no se reutiliza
    }

    @Test
    void elNumeroDeReciboNuncaSeRepite() throws Exception {
        TicketCsvRepository repo = repo();
        repo.cargar();
        assertEquals("T-0001", repo.siguienteId());
        assertEquals("T-0002", repo.siguienteId());

        // Reinicio de la aplicacion y archivo borrado: el consecutivo sigue.
        Files.delete(carpeta.resolve("tickets.csv"));
        TicketCsvRepository reiniciado = repo();
        reiniciado.cargar();
        assertEquals("T-0003", reiniciado.siguienteId());
    }

    @Test
    void unaLineaDanadaNoLiberaSuNumero() throws Exception {
        Files.writeString(carpeta.resolve("tickets.csv"), TicketCsvRepository.ENCABEZADO + "\n"
                + "T-0009;ABC123;CARRO;N;fecha mala;-;-;-;ACTIVO\n", StandardCharsets.UTF_8);
        TicketCsvRepository repo = repo();
        repo.cargar();
        assertEquals("T-0010", repo.siguienteId());
    }
}
