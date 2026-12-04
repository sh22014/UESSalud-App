package sv.ues.uessalud.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import sv.ues.uessalud.R;
import sv.ues.uessalud.util.Preferencias;

/** Muestra el logo unos segundos; si ya hay sesión va al Home, si no al Login. */
public class SplashActivity extends AppCompatActivity {

    private static final long DURACION_MS = 2500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean haySesion = Preferencias.uidSesion(this) != null;
            startActivity(new Intent(this, haySesion ? HomeActivity.class : LoginActivity.class));
            finish();
        }, DURACION_MS);
    }
}