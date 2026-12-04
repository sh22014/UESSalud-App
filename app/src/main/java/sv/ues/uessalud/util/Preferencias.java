package sv.ues.uessalud.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * SharedPreferences CIFRADAS: sesión, token JWT, "Recordarme" y fecha de la última sincronización.
 * Todo queda encriptado en el teléfono, no en texto plano.
 */
public final class Preferencias {

    private static final String ARCHIVO = "ues_salud_seguro";

    // "Recordarme"
    private static final String K_RECORDAR = "recordar";
    private static final String K_CORREO = "correo_recordado";
    private static final String K_PASSWORD = "password_recordado";

    // Sesión iniciada
    private static final String K_UID_SESION = "uid_sesion";
    private static final String K_TOKEN = "token";
    private static final String K_ROL = "rol";
    private static final String K_NOMBRE = "nombre";

    // Sincronización
    private static final String K_ULTIMO_SYNC = "ultimo_sync";
    private static final String K_ULTIMO_USUARIO = "ultimo_usuario";

    // Cambio de contraseña pendiente (lo usa PerfilActivity)
    private static final String K_PWD_UID = "pwd_uid_pendiente";
    private static final String K_PWD_ACTUAL = "pwd_actual_pendiente";
    private static final String K_PWD_NUEVA = "pwd_nueva_pendiente";

    private static SharedPreferences prefs;

    private Preferencias() {
    }

    private static synchronized SharedPreferences prefs(Context context) {
        if (prefs == null) {
            try {
                Context app = context.getApplicationContext();
                MasterKey llave = new MasterKey.Builder(app)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build();
                prefs = EncryptedSharedPreferences.create(app, ARCHIVO, llave,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            } catch (GeneralSecurityException | IOException e) {
                throw new IllegalStateException("No se pudo abrir el almacenamiento cifrado", e);
            }
        }
        return prefs;
    }

    // ---------- Recordarme ----------

    public static void guardarRecordarme(Context c, String correo, String password) {
        prefs(c).edit()
                .putBoolean(K_RECORDAR, true)
                .putString(K_CORREO, correo)
                .putString(K_PASSWORD, password)
                .apply();
    }

    public static void borrarRecordarme(Context c) {
        prefs(c).edit().remove(K_RECORDAR).remove(K_CORREO).remove(K_PASSWORD).apply();
    }

    public static boolean hayRecordarme(Context c) {
        return prefs(c).getBoolean(K_RECORDAR, false);
    }

    public static String correoRecordado(Context c) {
        return prefs(c).getString(K_CORREO, "");
    }

    public static String passwordRecordado(Context c) {
        return prefs(c).getString(K_PASSWORD, "");
    }

    // ---------- Sesión ----------

    /** token puede ser null cuando se entra sin internet. */
    public static void guardarSesion(Context c, String uid, String token, String rol, String nombre) {
        SharedPreferences.Editor editor = prefs(c).edit()
                .putString(K_UID_SESION, uid)
                .putString(K_ROL, rol)
                .putString(K_NOMBRE, nombre);
        if (token != null) {
            editor.putString(K_TOKEN, token);
        }
        editor.apply();
    }

    public static String uidSesion(Context c) {
        return prefs(c).getString(K_UID_SESION, null);
    }

    public static String token(Context c) {
        return prefs(c).getString(K_TOKEN, null);
    }

    public static String rol(Context c) {
        return prefs(c).getString(K_ROL, "AFILIADO");
    }

    public static String nombre(Context c) {
        return prefs(c).getString(K_NOMBRE, "");
    }

    public static void cerrarSesion(Context c) {
        prefs(c).edit()
                .remove(K_UID_SESION)
                .remove(K_TOKEN)
                .remove(K_ROL)
                .remove(K_NOMBRE)
                .apply();
    }

    // ---------- Sincronización ----------

    public static long ultimoSync(Context c) {
        return prefs(c).getLong(K_ULTIMO_SYNC, 0L);
    }

    public static void guardarUltimoSync(Context c, long servidorTiempo) {
        prefs(c).edit().putLong(K_ULTIMO_SYNC, servidorTiempo).apply();
    }

    public static String ultimoUsuario(Context c) {
        return prefs(c).getString(K_ULTIMO_USUARIO, null);
    }

    public static void guardarUltimoUsuario(Context c, String uid) {
        prefs(c).edit().putString(K_ULTIMO_USUARIO, uid).apply();
    }

    // ---------- Contraseña pendiente (PerfilActivity) ----------

    public static void guardarCambioPasswordPendiente(Context c, String uid, String actual, String nueva) {
        SharedPreferences.Editor editor = prefs(c).edit();
        if (!prefs(c).contains(K_PWD_ACTUAL)) {
            editor.putString(K_PWD_ACTUAL, actual);
        }
        editor.putString(K_PWD_UID, uid).putString(K_PWD_NUEVA, nueva).apply();
    }

    public static String uidPasswordPendiente(Context c) {
        return prefs(c).getString(K_PWD_UID, null);
    }

    public static String passwordActualPendiente(Context c) {
        return prefs(c).getString(K_PWD_ACTUAL, null);
    }

    public static String passwordNuevaPendiente(Context c) {
        return prefs(c).getString(K_PWD_NUEVA, null);
    }

    public static void borrarCambioPasswordPendiente(Context c) {
        prefs(c).edit().remove(K_PWD_UID).remove(K_PWD_ACTUAL).remove(K_PWD_NUEVA).apply();
    }
}