package sv.ues.uessalud.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import sv.ues.uessalud.R;
import sv.ues.uessalud.ui.HomeActivity;

/** Muestra notificaciones en el teléfono (cita confirmada, cancelada o rechazada). */
public final class Notificaciones {

    private static final String CANAL = "citas_ues_salud";

    private Notificaciones() {
    }

    public static void mostrar(Context context, String titulo, String texto) {
        Context app = context.getApplicationContext();

        // Android 8+: las notificaciones necesitan un canal
        NotificationManager manager =
                (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CANAL, "Citas médicas", NotificationManager.IMPORTANCE_DEFAULT));
        }

        // Android 13+: el usuario debe haber dado permiso
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent abrir = new Intent(app, HomeActivity.class);
        abrir.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent alTocar = PendingIntent.getActivity(app, 0, abrir,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder notificacion = new NotificationCompat.Builder(app, CANAL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(alTocar)
                .setAutoCancel(true);

        NotificationManagerCompat.from(app)
                .notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), notificacion.build());
    }
}