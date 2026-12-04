package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.data.Usuario;
import sv.ues.uessalud.data.UsuarioDao;
import sv.ues.uessalud.databinding.ActivityPerfilBinding;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Preferencias;
import sv.ues.uessalud.util.Red;
import sv.ues.uessalud.util.Seguridad;
import sv.ues.uessalud.util.Validaciones;

/**
 * actualizar nombre y contraseña (con confirmación),
 * en local y en la nube. Si no hay internet, queda pendiente y se
 * reintenta cada vez que se abre esta pantalla.
 */
public class PerfilActivity extends AppCompatActivity {

    private ActivityPerfilBinding binding;
    private String uid;
    private Usuario usuario;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPerfilBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        uid = Preferencias.uidSesion(this);

        // al abrir el perfil se intenta subir lo que esté pendiente
        SyncManager.sincronizar(this);

        AppDatabase.get(this).usuarioDao().observarPorUid(uid).observe(this, u -> {
            if (u == null) {
                return;
            }
            boolean primeraCarga = usuario == null;
            usuario = u;
            binding.tvCorreo.setText(u.correo);

            boolean sincronizado = EstadoSync.SINCRONIZADO.equals(u.estadoSync);
            binding.tvEstadoSync.setText(sincronizado
                    ? "✓ Perfil sincronizado con la nube"
                    : "⏳ Cambios pendientes de sincronizar");
            binding.tvEstadoSync.setTextColor(sincronizado ? 0xFF2E7D32 : 0xFFE65100);

            if (primeraCarga) {
                binding.etNombre.setText(u.nombre);
            }
        });

        binding.btnGuardar.setOnClickListener(v -> validarYConfirmar());
    }

    private void validarYConfirmar() {
        if (usuario == null) {
            return;
        }
        String nombre = texto(binding.etNombre).trim();
        String actual = texto(binding.etActual);
        String nueva = texto(binding.etNueva);
        String confirmar = texto(binding.etConfirmar);

        binding.tilNombre.setError(null);
        binding.tilActual.setError(null);
        binding.tilNueva.setError(null);
        binding.tilConfirmar.setError(null);

        boolean valido = true;
        if (!Validaciones.nombreValido(nombre)) {
            binding.tilNombre.setError("El nombre debe tener al menos 7 caracteres");
            valido = false;
        }

        boolean cambiaPassword = !actual.isEmpty() || !nueva.isEmpty() || !confirmar.isEmpty();
        if (cambiaPassword) {
            if (actual.isEmpty()) {
                binding.tilActual.setError("Ingresa tu contraseña actual");
                valido = false;
            }
            if (!Validaciones.passwordValida(nueva)) {
                binding.tilNueva.setError("Mínimo 8 caracteres, solo letras y números, con al menos uno de cada");
                valido = false;
            }
            if (!nueva.equals(confirmar)) {
                binding.tilConfirmar.setError("Las contraseñas no coinciden");
                valido = false;
            }
        }
        if (!valido) {
            return;
        }
        if (!cambiaPassword && nombre.equals(usuario.nombre)) {
            Toast.makeText(this, "No hay cambios para guardar", Toast.LENGTH_SHORT).show();
            return;
        }

        // Confirmación antes de actualizar
        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirmar cambios")
                .setMessage("Se actualizará tu " + (cambiaPassword ? "nombre y contraseña" : "nombre")
                        + ". ¿Deseas continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Sí, actualizar", (d, w) ->
                        guardar(nombre, cambiaPassword ? actual : null, cambiaPassword ? nueva : null))
                .show();
    }

    private void guardar(String nombre, String actual, String nueva) {
        AppDatabase.EJECUTOR.execute(() -> {
            UsuarioDao dao = AppDatabase.get(this).usuarioDao();
            Usuario u = dao.buscarPorUid(uid);
            if (u == null) {
                return;
            }

            if (nueva != null) {
                // Se comprueba la contraseña actual contra el hash guardado
                if (!Seguridad.verificar(actual, u.salt, u.passwordHash)) {
                    runOnUiThread(() -> binding.tilActual.setError("La contraseña actual no es correcta"));
                    return;
                }
                u.salt = Seguridad.generarSalt();
                u.passwordHash = Seguridad.hash(nueva, u.salt);
                Preferencias.guardarCambioPasswordPendiente(this, uid, actual, nueva);
                if (Preferencias.hayRecordarme(this)) {
                    Preferencias.guardarRecordarme(this, u.correo, nueva);
                }
            }
            u.nombre = nombre;
            u.estadoSync = EstadoSync.PENDIENTE_ACTUALIZAR;

            dao.actualizar(u);                                // 1) local
            SyncManager.sincronizar(getApplicationContext()); // 2) nube

            runOnUiThread(() -> {
                binding.etActual.setText("");
                binding.etNueva.setText("");
                binding.etConfirmar.setText("");
                Toast.makeText(this, Red.hayInternet(this)
                                ? "Perfil actualizado"
                                : "Perfil guardado sin conexión. Se sincronizará al volver internet.",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private String texto(EditText campo) {
        return campo.getText() != null ? campo.getText().toString() : "";
    }
}