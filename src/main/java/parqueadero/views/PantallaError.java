package parqueadero.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Pantalla que se muestra si no se pueden abrir los archivos de datos: la aplicación sigue abierta. */
public final class PantallaError {

    private PantallaError() {
    }

    public static Scene crearEscena(String mensaje, Runnable reintentar) {
        Label titulo = new Label("No se pudo abrir la carpeta de datos");
        titulo.getStyleClass().add("titulo");
        Label detalle = new Label(mensaje);
        detalle.setWrapText(true);
        Button botonReintentar = new Button("Reintentar");
        botonReintentar.setOnAction(evento -> reintentar.run());

        VBox caja = new VBox(14, titulo, detalle, botonReintentar);
        caja.setAlignment(Pos.CENTER_LEFT);
        caja.setPadding(new Insets(24));
        caja.getStyleClass().add("raiz");
        Scene escena = new Scene(caja, 620, 240);
        Estilos.aplicar(escena);
        return escena;
    }
}
