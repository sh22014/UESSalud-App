package sv.ues.uessalud.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Base de datos local (Room / SQLite, archivo "ues_salud.db").
 * Versión 2: tablas iguales a las de la API (especialidad, medico, cita, consulta).
 */
@Database(entities = {Usuario.class, Cita.class, Especialidad.class, Medico.class, Consulta.class},
        version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract UsuarioDao usuarioDao();

    public abstract CitaDao citaDao();

    public abstract EspecialidadDao especialidadDao();

    public abstract MedicoDao medicoDao();

    public abstract ConsultaDao consultaDao();

    /** Room no permite consultas en el hilo principal: se usan en este hilo aparte. */
    public static final ExecutorService EJECUTOR = Executors.newSingleThreadExecutor();

    private static volatile AppDatabase instancia;

    public static AppDatabase get(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "ues_salud.db")
                            // al cambiar de versión se recrea la base; los datos vuelven con la sincronización
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instancia;
    }
}