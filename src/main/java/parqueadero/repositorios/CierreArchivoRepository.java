package parqueadero.repositorios;

import parqueadero.entidades.CierreCaja;
import parqueadero.excepciones.ArchivoException;
import parqueadero.utilidades.Energia;
import parqueadero.utilidades.Fechas;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Escribe datos/cierre_AAAA-MM-DD.txt. Si el archivo ya existe, se vuelve a generar. */
public class CierreArchivoRepository implements CierreRepository {

    private final Path carpeta;

    public CierreArchivoRepository(Path carpeta) {
        this.carpeta = carpeta;
    }

    @Override
    public Path guardar(CierreCaja c) throws ArchivoException {
        String texto = "CIERRE;" + Fechas.formatear(c.dia()) + "\n"
                + "CARRO;" + c.carros().cantidad() + ";" + c.carros().valor() + "\n"
                + "CAMIONETA;" + c.camionetas().cantidad() + ";" + c.camionetas().valor() + "\n"
                + "MOTO;" + c.motos().cantidad() + ";" + c.motos().valor() + "\n"
                + "ENERGIA;" + Energia.formatear(c.kwhTotales()) + ";" + c.valorEnergia() + "\n"
                + "TOTAL;" + c.cantidadTotal() + ";" + c.valorTotal() + "\n";
        Path destino = carpeta.resolve("cierre_" + Fechas.FECHA_ISO.format(c.dia()) + ".txt");
        try {
            Files.createDirectories(carpeta);
            Files.writeString(destino, texto, StandardCharsets.UTF_8);
            return destino;
        } catch (IOException e) {
            throw new ArchivoException("No se pudo guardar el cierre de caja: " + e.getMessage(), e);
        }
    }
}
