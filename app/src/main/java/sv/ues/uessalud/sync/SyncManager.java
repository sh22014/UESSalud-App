package sv.ues.uessalud.sync;

import android.content.Context;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/** Programa la sincronización con la API (subir lo pendiente y bajar lo nuevo). */
public final class SyncManager {

    private static final String NOMBRE_TRABAJO = "sincronizacion_ues_salud";

    private SyncManager() {
    }

    /**
     * WorkManager espera a que haya internet (CONNECTED):
     * con internet se ejecuta en segundos; sin internet, apenas vuelva la conexión.
     */
    public static void sincronizar(Context context) {
        Constraints restricciones = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest trabajo = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(restricciones)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(NOMBRE_TRABAJO, ExistingWorkPolicy.APPEND_OR_REPLACE, trabajo);
    }
}