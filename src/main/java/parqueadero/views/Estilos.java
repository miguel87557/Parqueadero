package parqueadero.views;

import javafx.scene.Scene;

import java.net.URL;

/** Carga la hoja de estilos de las vistas. */
final class Estilos {

    private Estilos() {
    }

    static void aplicar(Scene escena) {
        URL hoja = Estilos.class.getResource("estilo.css");
        if (hoja != null) {
            escena.getStylesheets().add(hoja.toExternalForm());
        }
    }
}
