package parqueadero;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import parqueadero.excepciones.ArchivoException;
import parqueadero.repositorios.CierreArchivoRepository;
import parqueadero.repositorios.ErrorLogRepository;
import parqueadero.repositorios.TicketCsvRepository;
import parqueadero.servicios.CalculadoraTarifa;
import parqueadero.servicios.ParqueaderoService;
import parqueadero.servicios.ParqueaderoServiceImpl;
import parqueadero.vistas.VentanaPrincipal;

import java.nio.file.Path;

/** Punto de entrada: arma las capas (archivos -> servicio -> pantalla) y abre la ventana. */
public class Main extends Application {

    private static final Path CARPETA_DATOS = Path.of("datos");

    @Override
    public void start(Stage ventana) {
        ParqueaderoService servicio;
        try {
            servicio = new ParqueaderoServiceImpl(
                    new TicketCsvRepository(CARPETA_DATOS, new ErrorLogRepository(CARPETA_DATOS)),
                    new CierreArchivoRepository(CARPETA_DATOS),
                    new CalculadoraTarifa());
        } catch (ArchivoException e) {
            Alert alerta = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alerta.setHeaderText("No se pudo abrir la carpeta de datos");
            alerta.showAndWait();
            Platform.exit();
            return;
        }

        VentanaPrincipal raiz = new VentanaPrincipal(servicio);
        Scene escena = new Scene(raiz, 1050, 720);
        var estilo = Main.class.getResource("vistas/estilo.css");
        if (estilo != null) {
            escena.getStylesheets().add(estilo.toExternalForm());
        }
        ventana.setTitle("Parqueadero El Cacique");
        ventana.setScene(escena);
        ventana.show();

        for (String aviso : servicio.avisosDeInicio()) {
            Alert alerta = new Alert(Alert.AlertType.WARNING, aviso);
            alerta.setHeaderText(null);
            alerta.initOwner(ventana);
            alerta.showAndWait();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
