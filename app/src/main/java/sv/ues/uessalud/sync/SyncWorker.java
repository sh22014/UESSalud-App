package sv.ues.uessalud.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.IOException;

import retrofit2.Response;
import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.data.Usuario;
import sv.ues.uessalud.remote.ApiClient;
import sv.ues.uessalud.remote.ApiService;
import sv.ues.uessalud.remote.Modelos.CambiosResponse;
import sv.ues.uessalud.remote.Modelos.CitaRequest;
import sv.ues.uessalud.remote.Modelos.ConsultaRequest;
import sv.ues.uessalud.util.Notificaciones;
import sv.ues.uessalud.util.Preferencias;

/**
 * Sincronización local <-> remota en segundo plano:
 * 1) SUBE a la API lo que se hizo en el teléfono (citas y consultas pendientes).
 * 2) BAJA de la API lo que cambió desde la última vez (GET /api/sync?desde=...).
 * Si no hay conexión con el servidor devuelve retry() y WorkManager lo reintenta.
 */
public class SyncWorker extends Worker {

    private static final String TAG = "SyncWorker";

    /** La API respondió 401: el token venció y hay que volver a iniciar sesión. */
    private static class SesionVencida extends Exception {
    }

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        if (Preferencias.token(c) == null) {
            return Result.success(); // sin sesión en línea no se puede sincronizar
        }
        AppDatabase db = AppDatabase.get(c);
        ApiService api = ApiClient.get(c);
        try {
            subirCitas(db, api);
            subirConsultas(db, api);
            bajarCambios(db, api);

            // El perfil se guarda en el teléfono
            for (Usuario u : db.usuarioDao().pendientes()) {
                db.usuarioDao().marcarSincronizado(u.uid);
            }
            Log.d(TAG, "Sincronización completada");
            return Result.success();
        } catch (SesionVencida e) {
            Log.w(TAG, "Token vencido: se debe iniciar sesión de nuevo");
            return Result.failure();
        } catch (IOException e) {
            Log.w(TAG, "Sin conexión con el servidor, se reintentará", e);
            return Result.retry();
        }
    }

    // ---------- 1. Subir citas ----------

    private void subirCitas(AppDatabase db, ApiService api) throws IOException, SesionVencida {
        Context c = getApplicationContext();
        String uid = Preferencias.uidSesion(c);
        boolean esAdmin = "ADMIN".equals(Preferencias.rol(c));
        for (Cita cita : db.citaDao().pendientes()) {
            // Solo se suben los cambios del usuario que tiene la sesión abierta.
            // Lo pendiente de otro usuario espera a que esa persona vuelva a entrar.
            boolean esSuya = uid != null && uid.equals(cita.afiliadoId);
            boolean cancelacionDelAdmin = esAdmin && EstadoSync.PENDIENTE_CANCELAR.equals(cita.estadoSync);
            if (!esSuya && !cancelacionDelAdmin) {
                continue;
            }
            Response<Cita> r;
            if (EstadoSync.PENDIENTE_CREAR.equals(cita.estadoSync)) {
                r = api.agendar(new CitaRequest(cita.id, cita.medicoId, cita.fecha, cita.hora, cita.motivo)).execute();
            } else if (EstadoSync.PENDIENTE_ACTUALIZAR.equals(cita.estadoSync)) {
                r = api.reprogramar(cita.id, new CitaRequest(null, cita.medicoId, cita.fecha, cita.hora, cita.motivo)).execute();
            } else if (EstadoSync.PENDIENTE_CANCELAR.equals(cita.estadoSync)) {
                r = api.cancelar(cita.id).execute();
            } else {
                continue;
            }

            if (r.code() == 401) {
                throw new SesionVencida();
            }
            String cuando = Cita.fechaVisible(cita.fecha) + " a las " + cita.hora;

            if (r.isSuccessful() && r.body() != null) {
                Cita delServidor = r.body();
                delServidor.estadoSync = EstadoSync.SINCRONIZADO;
                db.citaDao().insertar(delServidor);

                if (EstadoSync.PENDIENTE_CREAR.equals(cita.estadoSync)) {
                    Notificaciones.mostrar(c, "Cita confirmada", "Tu cita del " + cuando + " quedó agendada.");
                } else if (EstadoSync.PENDIENTE_CANCELAR.equals(cita.estadoSync)) {
                    Notificaciones.mostrar(c, "Cita cancelada", "Se canceló la cita del " + cuando + ".");
                } else {
                    Notificaciones.mostrar(c, "Cita reprogramada", "Tu cita ahora es el " + cuando + ".");
                }
            } else {
                // La API rechazó el cambio (por ejemplo, 409: la hora ya está ocupada)
                String motivo = ApiClient.mensajeError(r);
                if (EstadoSync.PENDIENTE_CREAR.equals(cita.estadoSync)) {
                    db.citaDao().eliminarPorId(cita.id);
                    Notificaciones.mostrar(c, "No se pudo agendar la cita", motivo);
                } else {
                    Notificaciones.mostrar(c, "No se pudo actualizar la cita", motivo);
                    Preferencias.guardarUltimoSync(c, 0L); // se vuelve a bajar la versión del servidor
                    cita.estadoSync = EstadoSync.SINCRONIZADO;
                    db.citaDao().actualizar(cita);
                }
            }
        }
    }

    // ---------- 1. Subir consultas (expediente) ----------

    private void subirConsultas(AppDatabase db, ApiService api) throws IOException, SesionVencida {
        Context c = getApplicationContext();
        String miMedicoId = db.medicoDao().idDeUsuario(Preferencias.uidSesion(c));
        for (Consulta consulta : db.consultaDao().pendientes()) {
            // Solo el médico que la escribió puede subirla
            if (miMedicoId == null || !miMedicoId.equals(consulta.medicoId)) {
                continue;
            }
            Response<Consulta> r = api.registrarConsulta(new ConsultaRequest(consulta.id, consulta.citaId,
                    consulta.diagnostico, consulta.tratamiento, consulta.notas)).execute();

            if (r.code() == 401) {
                throw new SesionVencida();
            }
            if (r.isSuccessful() && r.body() != null) {
                Consulta delServidor = r.body();
                delServidor.estadoSync = EstadoSync.SINCRONIZADO;
                db.consultaDao().insertar(delServidor);
            } else {
                db.consultaDao().eliminarPorId(consulta.id);
                Preferencias.guardarUltimoSync(c, 0L);
                Notificaciones.mostrar(c, "No se pudo guardar la consulta", ApiClient.mensajeError(r));
            }
        }
    }

    // ---------- 2. Bajar cambios ----------

    private void bajarCambios(AppDatabase db, ApiService api) throws IOException, SesionVencida {
        Context c = getApplicationContext();
        Response<CambiosResponse> r = api.sync(Preferencias.ultimoSync(c)).execute();
        if (r.code() == 401) {
            throw new SesionVencida();
        }
        if (!r.isSuccessful() || r.body() == null) {
            throw new IOException("La API respondió " + r.code() + " al sincronizar");
        }
        CambiosResponse cambios = r.body();

        if (cambios.especialidades != null && !cambios.especialidades.isEmpty()) {
            db.especialidadDao().insertarTodas(cambios.especialidades);
        }
        if (cambios.medicos != null && !cambios.medicos.isEmpty()) {
            db.medicoDao().insertarTodos(cambios.medicos);
        }
        if (cambios.citas != null) {
            for (Cita cita : cambios.citas) {
                // si en el teléfono hay un cambio sin subir, no se pisa
                if (db.citaDao().esPendiente(cita.id) == 0) {
                    cita.estadoSync = EstadoSync.SINCRONIZADO;
                    db.citaDao().insertar(cita);
                }
            }
        }
        if (cambios.consultas != null) {

            for (Consulta consulta : cambios.consultas) {
                if (db.consultaDao().esPendiente(consulta.id) == 0) {
                    consulta.estadoSync = EstadoSync.SINCRONIZADO;
                    db.consultaDao().insertar(consulta);
                }
            }
        }
        Preferencias.guardarUltimoSync(c, cambios.servidorTiempo);
    }
}
