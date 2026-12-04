package sv.ues.uessalud.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.data.Usuario;
import sv.ues.uessalud.data.UsuarioDao;
import sv.ues.uessalud.databinding.ActivityLoginBinding;
import sv.ues.uessalud.remote.ApiClient;
import sv.ues.uessalud.remote.Modelos.LoginRequest;
import sv.ues.uessalud.remote.Modelos.TokenResponse;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Preferencias;
import sv.ues.uessalud.util.Red;
import sv.ues.uessalud.util.Seguridad;
import sv.ues.uessalud.util.Validaciones;

/**
 * Inicio de sesión.
 * Con internet: POST /api/auth/login (devuelve el token JWT y el rol).
 * Sin internet: se compara con el hash guardado en Room.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (Preferencias.hayRecordarme(this)) {
            binding.etCorreo.setText(Preferencias.correoRecordado(this));
            binding.etPassword.setText(Preferencias.passwordRecordado(this));
            binding.chipRecordarme.setChecked(true);
        }

        binding.btnIngresar.setOnClickListener(v -> iniciarSesion());
        binding.tvRegistrarme.setOnClickListener(v ->
                startActivity(new Intent(this, RegistroActivity.class)));
    }

    private void iniciarSesion() {
        String correo = texto(binding.etCorreo).trim().toLowerCase();
        String password = texto(binding.etPassword);

        binding.tilCorreo.setError(null);
        binding.tilPassword.setError(null);

        boolean valido = true;
        if (!Validaciones.correoValido(correo)) {
            binding.tilCorreo.setError("El usuario debe ser un correo electrónico válido");
            valido = false;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError("Ingresa tu contraseña");
            valido = false;
        }
        if (!valido) {
            return;
        }

        cargando(true);
        if (Red.hayInternet(this)) {
            loginEnLinea(correo, password);
        } else {
            loginSinConexion(correo, password);
        }
    }

    // ---------- Con internet: API ----------

    private void loginEnLinea(String correo, String password) {
        ApiClient.get(this).login(new LoginRequest(correo, password)).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(@NonNull Call<TokenResponse> call, @NonNull Response<TokenResponse> r) {
                if (r.isSuccessful() && r.body() != null) {
                    guardarUsuarioLocal(r.body(), password);
                    return;
                }
                cargando(false);
                if (r.code() == 401) {
                    binding.tilPassword.setError("Correo o contraseña incorrectos");
                } else if (r.code() == 403) {
                    binding.tilCorreo.setError("La cuenta está desactivada");
                } else {
                    Toast.makeText(LoginActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<TokenResponse> call, @NonNull Throwable t) {
                // No se pudo llegar al servidor: se intenta con los datos guardados en el teléfono
                loginSinConexion(correo, password);
            }
        });
    }

    /** Guarda el usuario en Room (contraseña hasheada) para poder entrar sin internet. */
    private void guardarUsuarioLocal(TokenResponse t, String password) {
        AppDatabase.EJECUTOR.execute(() -> {
            UsuarioDao dao = AppDatabase.get(this).usuarioDao();
            Usuario usuario = dao.buscarPorUid(t.usuarioId);
            if (usuario == null) {
                usuario = new Usuario();
                usuario.uid = t.usuarioId;
            }
            usuario.correo = t.correo;
            usuario.nombre = t.nombre;
            usuario.rol = t.rol;
            usuario.salt = Seguridad.generarSalt();
            usuario.passwordHash = Seguridad.hash(password, usuario.salt);
            usuario.estadoSync = EstadoSync.SINCRONIZADO;
            dao.insertar(usuario);

            prepararDatosDelUsuario(t.usuarioId);
            Preferencias.guardarSesion(this, t.usuarioId, t.token, t.rol, t.nombre);
            runOnUiThread(() -> entrar(t.correo, password));
        });
    }

    // ---------- Sin internet: Room ----------

    private void loginSinConexion(String correo, String password) {
        AppDatabase.EJECUTOR.execute(() -> {
            Usuario usuario = AppDatabase.get(this).usuarioDao().buscarPorCorreo(correo);
            boolean correcto = usuario != null
                    && Seguridad.verificar(password, usuario.salt, usuario.passwordHash);
            if (correcto) {
                prepararDatosDelUsuario(usuario.uid);
                Preferencias.guardarSesion(this, usuario.uid, null, usuario.rol, usuario.nombre);
            }
            runOnUiThread(() -> {
                if (correcto) {
                    Toast.makeText(this, "Sin conexión con el servidor: sesión iniciada en modo local",
                            Toast.LENGTH_LONG).show();
                    entrar(correo, password);
                } else {
                    cargando(false);
                    binding.tilPassword.setError(
                            "Sin conexión: los datos no coinciden con los guardados en este teléfono");
                }
            });
        });
    }

    /** Si entra otro usuario, se vuelve a pedir todo a la API, pero NO se borra lo guardado. */
    private void prepararDatosDelUsuario(String uid) {
        if (!uid.equals(Preferencias.ultimoUsuario(this))) {
            Preferencias.guardarUltimoSync(this, 0L);
            Preferencias.guardarUltimoUsuario(this, uid);
        }
    }

    private void entrar(String correo, String password) {
        if (binding.chipRecordarme.isChecked()) {
            Preferencias.guardarRecordarme(this, correo, password);
        } else {
            Preferencias.borrarRecordarme(this);
        }
        SyncManager.sincronizar(getApplicationContext());
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }

    private void cargando(boolean activo) {
        binding.progress.setVisibility(activo ? View.VISIBLE : View.GONE);
        binding.btnIngresar.setEnabled(!activo);
    }

    private String texto(EditText campo) {
        return campo.getText() != null ? campo.getText().toString() : "";
    }
}