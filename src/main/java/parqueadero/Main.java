package parqueadero;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import parqueadero.exceptions.ArchivoException;
import parqueadero.repositories.BitacoraErroresRepository;
import parqueadero.repositories.CierreArchivoRepository;
import parqueadero.repositories.TicketCsvRepository;
import parqueadero.services.CalculadoraTarifa;
import parqueadero.services.ParqueaderoService;
import parqueadero.services.ParqueaderoServiceImpl;
import parqueadero.views.PantallaError;
import parqueadero.views.VentanaPrincipal;

import java.nio.file.Path;

/** Punto de entrada: solo arma las capas (archivos -> servicio -> pantalla) y abre la ventana. */
public class Main extends Application {

    private static final Path CARPETA_DATOS = Path.of("datos");

    @Override
    public void start(Stage ventana) {
        ventana.setTitle("Parqueadero El Cacique");
        armarYMostrar(ventana);
        ventana.show();
    }

    /** Si los archivos no se pueden abrir, la ventana queda con un mensaje y un botón para reintentar. */
    private void armarYMostrar(Stage ventana) {
        try {
            ParqueaderoService servicio = armarServicio();
            VentanaPrincipal vista = new VentanaPrincipal(servicio);
            ventana.setScene(vista.crearEscena());
            Platform.runLater(() -> vista.mostrarAvisosDeInicio(ventana));
        } catch (ArchivoException e) {
            ventana.setScene(PantallaError.crearEscena(e.getMessage(), () -> armarYMostrar(ventana)));
        }
    }

    private ParqueaderoService armarServicio() throws ArchivoException {
        return new ParqueaderoServiceImpl(
                new TicketCsvRepository(CARPETA_DATOS, new BitacoraErroresRepository(CARPETA_DATOS)),
                new CierreArchivoRepository(CARPETA_DATOS),
                new CalculadoraTarifa());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
