package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

import sv.ues.uessalud.databinding.ActivityMapaBinding;

/**
 * Punto 10: muestra un mapa de Google integrado en la app con un punto
 * en la Unidad de Salud de la UES-FMOcc (Santa Ana).
 * Usa el mapa embebido de Google dentro de un WebView (no requiere API key).
 */
public class MapaActivity extends AppCompatActivity {

    // Coordenadas de la Unidad de Salud (clic derecho en Google Maps para copiarlas)
    private static final double LATITUD = 13.970512;
    private static final double LONGITUD = -89.574321;
    private static final int ZOOM = 17;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMapaBinding binding = ActivityMapaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        WebView web = binding.webMapa;
        WebSettings ajustes = web.getSettings();
        ajustes.setJavaScriptEnabled(true);   // Google Maps lo necesita
        ajustes.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient()); // abre el mapa dentro de la app

        // Mapa de Google centrado en el punto, con un pin en esas coordenadas
        String urlMapa = "https://maps.google.com/maps?q=" + LATITUD + "," + LONGITUD
                + "&z=" + ZOOM + "&output=embed";

        String html = "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<style>html,body{margin:0;padding:0;height:100%;}"
                + "iframe{border:0;width:100%;height:100%;}</style></head>"
                + "<body><iframe src='" + urlMapa + "' allowfullscreen></iframe></body></html>";

        web.loadDataWithBaseURL("https://maps.google.com", html, "text/html", "UTF-8", null);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}