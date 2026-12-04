package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.UUID;

import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.databinding.ActivityConsultaBinding;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Red;

/**
 * Rol MEDICO: atender una cita y registrar el expediente
 * (diagnóstico, tratamiento y notas). Se guarda en Room y luego se sube a la API.
 */
public class ConsultaActivity extends AppCompatActivity {

    public static final String EXTRA_CITA_ID = "cita_id";

    private ActivityConsultaBinding binding;
    private Cita cita;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityConsultaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        setTitle("Atender cita");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        String citaId = getIntent().getStringExtra(EXTRA_CITA_ID);
        AppDatabase.EJECUTOR.execute(() -> {
            Cita c = AppDatabase.get(this).citaDao().buscarPorId(citaId);
            runOnUiThread(() -> {
                if (c == null) {
                    finish();
                    return;
                }
                cita = c;
                binding.tvInfoCita.setText("Fecha: " + Cita.fechaVisible(c.fecha) + "  ·  " + c.hora
                        + "\nMotivo: " + c.motivo);
            });
        });

        binding.btnGuardar.setOnClickListener(v -> confirmar());
    }

    private void confirmar() {
        if (cita == null) {
            return;
        }
        String diagnostico = texto(binding.etDiagnostico).trim();
        binding.tilDiagnostico.setError(null);
        if (diagnostico.length() < 3) {
            binding.tilDiagnostico.setError("Escribe el diagnóstico");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Guardar consulta")
                .setMessage("La cita quedará como ATENDIDA y la consulta se agregará al expediente del paciente.")
                .setNegativeButton("Revisar", null)
                .setPositiveButton("Guardar", (d, w) -> guardar(diagnostico))
                .show();
    }

    private void guardar(String diagnostico) {
        Consulta consulta = new Consulta();
        consulta.id = UUID.randomUUID().toString();
        consulta.citaId = cita.id;
        consulta.afiliadoId = cita.afiliadoId;
        consulta.medicoId = cita.medicoId;
        consulta.fecha = cita.fecha;
        consulta.diagnostico = diagnostico;
        consulta.tratamiento = texto(binding.etTratamiento).trim();
        consulta.notas = texto(binding.etNotas).trim();
        consulta.actualizado = System.currentTimeMillis();
        consulta.estadoSync = EstadoSync.PENDIENTE_CREAR;

        AppDatabase.EJECUTOR.execute(() -> {
            AppDatabase db = AppDatabase.get(this);
            db.consultaDao().insertar(consulta);   // 1) local
            cita.estado = Cita.ATENDIDA;           // se ve atendida de inmediato
            db.citaDao().actualizar(cita);
            SyncManager.sincronizar(getApplicationContext()); // 2) remoto

            runOnUiThread(() -> {
                Toast.makeText(this, Red.hayInternet(this)
                                ? "Consulta guardada"
                                : "Consulta guardada sin conexión. Se sincronizará al volver internet.",
                        Toast.LENGTH_LONG).show();
                finish();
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