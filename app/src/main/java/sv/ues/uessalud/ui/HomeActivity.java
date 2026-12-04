package sv.ues.uessalud.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.HashMap;
import java.util.Map;

import sv.ues.uessalud.R;
import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.CitaDao;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.Especialidad;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.databinding.ActivityHomeBinding;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Preferencias;
import sv.ues.uessalud.util.Red;

/**
 * Pantalla principal. Cambia según el rol:
 * - AFILIADO: sus citas; + para agendar, tocar para reprogramar, mantener presionado para cancelar.
 * - MEDICO: su agenda; tocar una cita agendada para atenderla (expediente).
 * - ADMIN: todas las citas y el menú "Gestionar médicos".
 */
public class HomeActivity extends AppCompatActivity {

    private static final String AFILIADO = "AFILIADO";
    private static final String MEDICO = "MEDICO";
    private static final String ADMIN = "ADMIN";

    private ActivityHomeBinding binding;
    private String uid;
    private String rol;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        uid = Preferencias.uidSesion(this);
        if (uid == null) {
            irALogin();
            return;
        }
        rol = Preferencias.rol(this);

        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setSubtitle("Hola, " + Preferencias.nombre(this));

        configurarSegunRol();

        CitaAdapter adapter = new CitaAdapter(new CitaAdapter.Listener() {
            @Override
            public void alTocar(Cita cita) {
                tocarCita(cita);
            }

            @Override
            public void alMantenerPresionado(Cita cita) {
                if (!MEDICO.equals(rol) && Cita.AGENDADA.equals(cita.estado)) {
                    confirmarCancelar(cita);
                }
            }
        });
        binding.rvCitas.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCitas.setAdapter(adapter);

        AppDatabase db = AppDatabase.get(this);

        // ADMIN ve todas; AFILIADO y MEDICO solo las suyas (también sin internet)
        (ADMIN.equals(rol) ? db.citaDao().observarTodas() : db.citaDao().observarDeUsuario(uid))
                .observe(this, citas -> {
                    adapter.setCitas(citas);
                    binding.tvVacio.setVisibility(citas.isEmpty() ? View.VISIBLE : View.GONE);
                });
        db.especialidadDao().observarTodas().observe(this, lista -> {
            Map<String, String> nombres = new HashMap<>();
            for (Especialidad e : lista) {
                nombres.put(e.id, e.nombre);
            }
            adapter.setEspecialidades(nombres);
        });
        db.medicoDao().observarTodos().observe(this, lista -> {
            Map<String, String> nombres = new HashMap<>();
            for (Medico m : lista) {
                nombres.put(m.id, m.nombre);
            }
            adapter.setMedicos(nombres);
        });

        binding.fabAgregar.setOnClickListener(v ->
                startActivity(new Intent(this, CitaFormActivity.class)));

        pedirPermisoNotificaciones();
    }

    private void configurarSegunRol() {
        if (MEDICO.equals(rol)) {
            binding.tvTitulo.setText("Mi agenda");
            binding.tvAyuda.setText("Toca una cita agendada para atender al paciente.");
            binding.tvVacio.setText("No tienes citas en tu agenda.");
            binding.fabAgregar.setVisibility(View.GONE);
        } else if (ADMIN.equals(rol)) {
            binding.tvTitulo.setText("Citas de la Unidad de Salud");
            binding.tvAyuda.setText("Mantén presionada una cita agendada para cancelarla.");
            binding.tvVacio.setText("No hay citas registradas.");
            binding.fabAgregar.setVisibility(View.GONE);
        } else {
            binding.tvTitulo.setText("Mis citas médicas");
            binding.tvAyuda.setText("Toca una cita para reprogramarla o mantenla presionada para cancelarla.");
            binding.tvVacio.setText("Aún no tienes citas.\nToca + para agendar una.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (uid != null) {
            SyncManager.sincronizar(this);
        }
    }

    // ---------- Tocar una cita ----------

    private void tocarCita(Cita cita) {
        if (MEDICO.equals(rol)) {
            if (Cita.AGENDADA.equals(cita.estado)) {
                Intent intent = new Intent(this, ConsultaActivity.class);
                intent.putExtra(ConsultaActivity.EXTRA_CITA_ID, cita.id);
                startActivity(intent);
            } else {
                verConsulta(cita);
            }
        } else if (AFILIADO.equals(rol) && Cita.AGENDADA.equals(cita.estado)) {
            Intent intent = new Intent(this, CitaFormActivity.class);
            intent.putExtra(CitaFormActivity.EXTRA_ID, cita.id);
            startActivity(intent);
        } else {
            verConsulta(cita);
        }
    }

    /** Muestra el diagnóstico si la cita ya fue atendida. */
    private void verConsulta(Cita cita) {
        AppDatabase.EJECUTOR.execute(() -> {
            Consulta consulta = AppDatabase.get(this).consultaDao().buscarPorCita(cita.id);
            runOnUiThread(() -> {
                if (consulta == null) {
                    Toast.makeText(this, "Cita " + (cita.estado != null ? cita.estado.toLowerCase() : ""),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Consulta del " + Cita.fechaVisible(consulta.fecha))
                        .setMessage("Diagnóstico:\n" + consulta.diagnostico
                                + "\n\nTratamiento:\n" + vacio(consulta.tratamiento)
                                + "\n\nNotas:\n" + vacio(consulta.notas))
                        .setPositiveButton("Cerrar", null)
                        .show();
            });
        });
    }

    private String vacio(String texto) {
        return texto == null || texto.trim().isEmpty() ? "—" : texto;
    }

    // ---------- Cancelar ----------

    private void confirmarCancelar(Cita cita) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancelar cita")
                .setMessage("¿Seguro que deseas cancelar la cita del "
                        + Cita.fechaVisible(cita.fecha) + " a las " + cita.hora + "?")
                .setNegativeButton("No", null)
                .setPositiveButton("Sí, cancelar", (dialogo, cual) -> cancelar(cita))
                .show();
    }

    private void cancelar(Cita cita) {
        AppDatabase.EJECUTOR.execute(() -> {
            CitaDao dao = AppDatabase.get(this).citaDao();
            if (EstadoSync.PENDIENTE_CREAR.equals(cita.estadoSync)) {
                dao.eliminarPorId(cita.id); // nunca llegó al servidor: se borra en local
            } else {
                cita.estado = Cita.CANCELADA;
                cita.estadoSync = EstadoSync.PENDIENTE_CANCELAR;
                cita.actualizado = System.currentTimeMillis();
                dao.actualizar(cita);
                SyncManager.sincronizar(getApplicationContext());
            }
            runOnUiThread(() -> Toast.makeText(this,
                    Red.hayInternet(this) ? "Cancelando cita..."
                            : "Cita cancelada sin conexión. Se avisará al servidor al volver internet.",
                    Toast.LENGTH_LONG).show());
        });
    }

    // ---------- Menú ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_home, menu);
        menu.findItem(R.id.menu_expediente).setVisible(!ADMIN.equals(rol));
        menu.findItem(R.id.menu_expediente).setTitle(MEDICO.equals(rol) ? "Consultas registradas" : "Mi expediente");
        menu.findItem(R.id.menu_medicos).setVisible(ADMIN.equals(rol));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_sincronizar) {
            SyncManager.sincronizar(this);
            Toast.makeText(this, Red.hayInternet(this) ? "Sincronizando..."
                    : "Sin internet: se sincronizará al volver la conexión", Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.menu_expediente) {
            startActivity(new Intent(this, ExpedienteActivity.class));
            return true;
        } else if (id == R.id.menu_medicos) {
            startActivity(new Intent(this, AdminMedicosActivity.class));
            return true;
        } else if (id == R.id.menu_perfil) {
            startActivity(new Intent(this, PerfilActivity.class));
            return true;
        } else if (id == R.id.menu_mapa) {
            startActivity(new Intent(this, MapaActivity.class));
            return true;
        } else if (id == R.id.menu_cerrar_sesion) {
            Preferencias.cerrarSesion(this);
            irALogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }

    private void irALogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}