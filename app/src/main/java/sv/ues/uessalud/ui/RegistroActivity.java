package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import sv.ues.uessalud.databinding.ActivityRegistroBinding;
import sv.ues.uessalud.remote.ApiClient;
import sv.ues.uessalud.remote.Modelos.RegistroRequest;
import sv.ues.uessalud.remote.Modelos.TokenResponse;
import sv.ues.uessalud.util.Red;
import sv.ues.uessalud.util.Validaciones;

/**
 * Registro de afiliados: POST /api/auth/registro.
 * La API guarda la contraseña cifrada con BCrypt y asigna el rol AFILIADO.
 */
public class RegistroActivity extends AppCompatActivity {

    private ActivityRegistroBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegistroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnRegistrar.setOnClickListener(v -> registrar());
        binding.tvIrLogin.setOnClickListener(v -> finish());
    }

    private void registrar() {
        String correo = texto(binding.etCorreo).trim().toLowerCase();
        String nombre = texto(binding.etNombre).trim();
        String password = texto(binding.etPassword);
        String confirmar = texto(binding.etConfirmar);

        binding.tilCorreo.setError(null);
        binding.tilNombre.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmar.setError(null);

        boolean valido = true;
        if (!Validaciones.correoValido(correo)) {
            binding.tilCorreo.setError("Ingresa un correo válido (ej. ab12345@ues.edu.sv)");
            valido = false;
        }
        if (!Validaciones.nombreValido(nombre)) {
            binding.tilNombre.setError("El nombre debe tener al menos 7 caracteres");
            valido = false;
        }
        if (!Validaciones.passwordValida(password)) {
            binding.tilPassword.setError("Mínimo 8 caracteres, solo letras y números, con al menos uno de cada");
            valido = false;
        }
        if (!password.equals(confirmar)) {
            binding.tilConfirmar.setError("Las contraseñas no coinciden");
            valido = false;
        }
        if (!valido) {
            return;
        }
        if (!Red.hayInternet(this)) {
            Toast.makeText(this, "Necesitas conexión a internet para crear tu cuenta", Toast.LENGTH_LONG).show();
            return;
        }

        cargando(true);
        RegistroRequest datos = new RegistroRequest(correo, nombre, password, carnetDesdeCorreo(correo));
        ApiClient.get(this).registro(datos).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(@NonNull Call<TokenResponse> call, @NonNull Response<TokenResponse> r) {
                cargando(false);
                if (r.isSuccessful()) {
                    Toast.makeText(RegistroActivity.this, "Cuenta creada. Ahora inicia sesión.",
                            Toast.LENGTH_LONG).show();
                    finish();
                } else if (r.code() == 409) {
                    binding.tilCorreo.setError("Ese correo ya está registrado");
                } else {
                    Toast.makeText(RegistroActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<TokenResponse> call, @NonNull Throwable t) {
                cargando(false);
                Toast.makeText(RegistroActivity.this, "No se pudo conectar con el servidor",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /** ab12345@ues.edu.sv -> AB12345 (si el correo tiene forma de carnet). */
    private String carnetDesdeCorreo(String correo) {
        String usuario = correo.contains("@") ? correo.substring(0, correo.indexOf('@')) : correo;
        return usuario.matches("^[a-z]{2}\\d{5}$") ? usuario.toUpperCase() : null;
    }

    private void cargando(boolean activo) {
        binding.progress.setVisibility(activo ? View.VISIBLE : View.GONE);
        binding.btnRegistrar.setEnabled(!activo);
    }

    private String texto(EditText campo) {
        return campo.getText() != null ? campo.getText().toString() : "";
    }
}