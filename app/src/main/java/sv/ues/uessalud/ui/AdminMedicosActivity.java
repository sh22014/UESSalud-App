package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Especialidad;
import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.databinding.ActivityListaBinding;
import sv.ues.uessalud.databinding.DialogMedicoBinding;
import sv.ues.uessalud.remote.ApiClient;
import sv.ues.uessalud.remote.Modelos.MedicoRequest;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Validaciones;

/**
 * Rol ADMIN: ver, registrar, activar y desactivar médicos.
 * Usa directamente la API (/api/admin/medicos), por eso necesita internet.
 */
public class AdminMedicosActivity extends AppCompatActivity {

    private ActivityListaBinding binding;
    private MedicoAdapter adapter;
    private final List<Especialidad> especialidades = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityListaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        setTitle("Gestionar médicos");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        adapter = new MedicoAdapter(this::cambiarEstado);
        binding.rvLista.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLista.setAdapter(adapter);
        binding.tvVacio.setText("No hay médicos registrados.");

        binding.fab.setVisibility(View.VISIBLE);
        binding.fab.setOnClickListener(v -> mostrarFormulario());

        // Nombres de las especialidades (desde Room)
        AppDatabase.get(this).especialidadDao().observarTodas().observe(this, lista -> {
            Map<String, String> nombres = new HashMap<>();
            especialidades.clear();
            for (Especialidad e : lista) {
                nombres.put(e.id, e.nombre);
                if (e.activo && !e.eliminado) {
                    especialidades.add(e);
                }
            }
            adapter.setEspecialidades(nombres);
        });

        cargarMedicos();
    }

    private void cargarMedicos() {
        binding.progress.setVisibility(View.VISIBLE);
        ApiClient.get(this).adminMedicos().enqueue(new Callback<List<Medico>>() {
            @Override
            public void onResponse(@NonNull Call<List<Medico>> call, @NonNull Response<List<Medico>> r) {
                binding.progress.setVisibility(View.GONE);
                if (r.isSuccessful() && r.body() != null) {
                    adapter.setMedicos(r.body());
                    binding.tvVacio.setVisibility(r.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(AdminMedicosActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Medico>> call, @NonNull Throwable t) {
                binding.progress.setVisibility(View.GONE);
                binding.tvVacio.setText("Sin conexión con el servidor.\nLa gestión de médicos necesita internet.");
                binding.tvVacio.setVisibility(View.VISIBLE);
            }
        });
    }

    // ---------- Activar / desactivar ----------

    private void cambiarEstado(Medico medico, boolean activo) {
        ApiClient.get(this).adminEstadoMedico(medico.id, activo).enqueue(new Callback<Medico>() {
            @Override
            public void onResponse(@NonNull Call<Medico> call, @NonNull Response<Medico> r) {
                if (r.isSuccessful()) {
                    Toast.makeText(AdminMedicosActivity.this,
                            medico.nombre + (activo ? " activado" : " desactivado"), Toast.LENGTH_SHORT).show();
                    SyncManager.sincronizar(getApplicationContext()); // actualiza el catálogo local
                } else {
                    Toast.makeText(AdminMedicosActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                }
                cargarMedicos();
            }

            @Override
            public void onFailure(@NonNull Call<Medico> call, @NonNull Throwable t) {
                Toast.makeText(AdminMedicosActivity.this, "Sin conexión con el servidor", Toast.LENGTH_LONG).show();
                cargarMedicos();
            }
        });
    }

    // ---------- Registrar médico ----------

    private void mostrarFormulario() {
        if (especialidades.isEmpty()) {
            Toast.makeText(this, "Aún no se han cargado las especialidades", Toast.LENGTH_SHORT).show();
            return;
        }
        DialogMedicoBinding form = DialogMedicoBinding.inflate(getLayoutInflater());
        form.spEspecialidad.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, especialidades));

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("Registrar médico")
                .setView(form.getRoot())
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null) // se configura abajo para validar sin cerrar
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> guardarMedico(form, dialogo)));
        dialogo.show();
    }

    private void guardarMedico(DialogMedicoBinding form, AlertDialog dialogo) {
        String nombre = texto(form.etNombre).trim();
        String correo = texto(form.etCorreo).trim().toLowerCase();
        form.tilNombre.setError(null);
        form.tilCorreo.setError(null);

        boolean valido = true;
        if (nombre.length() < 5) {
            form.tilNombre.setError("Escribe el nombre completo");
            valido = false;
        }
        if (!Validaciones.correoValido(correo)) {
            form.tilCorreo.setError("Correo no válido");
            valido = false;
        }
        if (!valido) {
            return;
        }
        Especialidad especialidad = (Especialidad) form.spEspecialidad.getSelectedItem();

        ApiClient.get(this).adminCrearMedico(new MedicoRequest(nombre, correo, especialidad.id))
                .enqueue(new Callback<Medico>() {
                    @Override
                    public void onResponse(@NonNull Call<Medico> call, @NonNull Response<Medico> r) {
                        if (r.isSuccessful()) {
                            dialogo.dismiss();
                            Toast.makeText(AdminMedicosActivity.this, "Médico registrado", Toast.LENGTH_SHORT).show();
                            SyncManager.sincronizar(getApplicationContext());
                            cargarMedicos();
                        } else if (r.code() == 409) {
                            form.tilCorreo.setError(ApiClient.mensajeError(r));
                        } else {
                            Toast.makeText(AdminMedicosActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Medico> call, @NonNull Throwable t) {
                        Toast.makeText(AdminMedicosActivity.this, "Sin conexión con el servidor", Toast.LENGTH_LONG).show();
                    }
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