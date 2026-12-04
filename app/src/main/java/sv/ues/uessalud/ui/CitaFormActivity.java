package sv.ues.uessalud.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.CitaDao;
import sv.ues.uessalud.data.Especialidad;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.databinding.ActivityCitaFormBinding;
import sv.ues.uessalud.remote.ApiClient;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Preferencias;
import sv.ues.uessalud.util.Red;

/**
 * Agendar (sin id) o reprogramar (con id) una cita.
 * Especialidad -> médico -> fecha -> hora libre (la API calcula las horas disponibles).
 * Siempre se guarda primero en Room y luego el SyncWorker la sube a la API.
 */
public class CitaFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "id_cita";

    private ActivityCitaFormBinding binding;
    private final List<Especialidad> especialidades = new ArrayList<>();
    private final List<Medico> medicos = new ArrayList<>();

    private Cita citaEditando;               // null = cita nueva
    private String especialidadPorSeleccionar;
    private String medicoPorSeleccionar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCitaFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Especialidades desde Room (llegan con la sincronización)
        AppDatabase.get(this).especialidadDao().observarActivas().observe(this, lista -> {
            especialidades.clear();
            especialidades.addAll(lista);
            binding.spEspecialidad.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, especialidades));
            seleccionarEspecialidad();
            if (lista.isEmpty()) {
                Toast.makeText(this, "Cargando especialidades... revisa tu conexión", Toast.LENGTH_LONG).show();
                SyncManager.sincronizar(this);
            }
        });

        binding.spEspecialidad.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cargarMedicos(especialidades.get(position).id);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        binding.spMedico.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Medico m = medicos.get(position);
                if (!m.id.equals(medicoPorSeleccionar)) {
                    binding.etHora.setText(""); // otro médico: hay que elegir hora otra vez
                }
                medicoPorSeleccionar = m.id;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        binding.etFecha.setOnClickListener(v -> elegirFecha());
        binding.etHora.setOnClickListener(v -> elegirHora());
        binding.btnGuardar.setOnClickListener(v -> guardar());

        String id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null) {
            setTitle("Agendar cita");
        } else {
            setTitle("Reprogramar cita");
            binding.btnGuardar.setText("Guardar cambios");
            cargarCita(id);
        }
    }

    // ---------- Spinners ----------

    private void seleccionarEspecialidad() {
        if (especialidadPorSeleccionar == null) {
            return;
        }
        for (int i = 0; i < especialidades.size(); i++) {
            if (especialidades.get(i).id.equals(especialidadPorSeleccionar)) {
                binding.spEspecialidad.setSelection(i);
                return;
            }
        }
    }

    private void cargarMedicos(String especialidadId) {
        AppDatabase.EJECUTOR.execute(() -> {
            List<Medico> lista = AppDatabase.get(this).medicoDao().activosPorEspecialidad(especialidadId);
            runOnUiThread(() -> {
                medicos.clear();
                medicos.addAll(lista);
                binding.spMedico.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_dropdown_item, medicos));
                for (int i = 0; i < medicos.size(); i++) {
                    if (medicos.get(i).id.equals(medicoPorSeleccionar)) {
                        binding.spMedico.setSelection(i);
                        break;
                    }
                }
            });
        });
    }

    /** Al reprogramar: se ponen los datos de la cita en el formulario. */
    private void cargarCita(String id) {
        AppDatabase.EJECUTOR.execute(() -> {
            Cita cita = AppDatabase.get(this).citaDao().buscarPorId(id);
            runOnUiThread(() -> {
                if (cita == null) {
                    finish();
                    return;
                }
                citaEditando = cita;
                especialidadPorSeleccionar = cita.especialidadId;
                medicoPorSeleccionar = cita.medicoId;
                seleccionarEspecialidad();
                cargarMedicos(cita.especialidadId);
                binding.etFecha.setText(Cita.fechaVisible(cita.fecha));
                binding.etHora.setText(cita.hora);
                binding.etMotivo.setText(cita.motivo);
            });
        });
    }

    private Medico medicoSeleccionado() {
        int posicion = binding.spMedico.getSelectedItemPosition();
        return posicion >= 0 && posicion < medicos.size() ? medicos.get(posicion) : null;
    }

    // ---------- Fecha y hora ----------

    private void elegirFecha() {
        Calendar hoy = Calendar.getInstance();
        DatePickerDialog dialogo = new DatePickerDialog(this, (vista, anio, mes, dia) -> {
            binding.etFecha.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", dia, mes + 1, anio));
            binding.etHora.setText(""); // otra fecha: hay que elegir hora otra vez
        }, hoy.get(Calendar.YEAR), hoy.get(Calendar.MONTH), hoy.get(Calendar.DAY_OF_MONTH));
        dialogo.getDatePicker().setMinDate(System.currentTimeMillis() - 1000); // no fechas pasadas
        dialogo.show();
    }

    /** Con internet muestra solo las horas libres; sin internet deja escoger una hora manual. */
    private void elegirHora() {
        Medico medico = medicoSeleccionado();
        String fecha = texto(binding.etFecha);
        if (medico == null) {
            Toast.makeText(this, "Primero selecciona el médico", Toast.LENGTH_SHORT).show();
            return;
        }
        if (fecha.isEmpty()) {
            binding.tilFecha.setError("Primero selecciona la fecha");
            return;
        }
        binding.tilFecha.setError(null);

        if (!Red.hayInternet(this)) {
            elegirHoraManual("Sin conexión: elige una hora. Se confirmará al sincronizar.");
            return;
        }

        String fechaApi = Cita.fechaApi(fecha);
        ApiClient.get(this).disponibilidad(medico.id, fechaApi).enqueue(new Callback<List<String>>() {
            @Override
            public void onResponse(@NonNull Call<List<String>> call, @NonNull Response<List<String>> r) {
                if (!r.isSuccessful() || r.body() == null) {
                    Toast.makeText(CitaFormActivity.this, ApiClient.mensajeError(r), Toast.LENGTH_LONG).show();
                    return;
                }
                List<String> horas = new ArrayList<>(r.body());
                // Al reprogramar, la hora actual de la cita también es válida
                if (citaEditando != null && medico.id.equals(citaEditando.medicoId)
                        && fechaApi.equals(citaEditando.fecha) && !horas.contains(citaEditando.hora)) {
                    horas.add(0, citaEditando.hora);
                }
                if (horas.isEmpty()) {
                    new MaterialAlertDialogBuilder(CitaFormActivity.this)
                            .setTitle("Sin horarios")
                            .setMessage("No hay horas disponibles ese día con " + medico.nombre
                                    + ". Los médicos atienden de lunes a viernes; prueba otra fecha.")
                            .setPositiveButton("Entendido", null)
                            .show();
                    return;
                }
                String[] opciones = horas.toArray(new String[0]);
                new MaterialAlertDialogBuilder(CitaFormActivity.this)
                        .setTitle("Horas disponibles")
                        .setItems(opciones, (d, cual) -> {
                            binding.etHora.setText(opciones[cual]);
                            binding.tilHora.setError(null);
                        })
                        .show();
            }

            @Override
            public void onFailure(@NonNull Call<List<String>> call, @NonNull Throwable t) {
                elegirHoraManual("No se pudo consultar el servidor: elige una hora. Se confirmará al sincronizar.");
            }
        });
    }

    private void elegirHoraManual(String aviso) {
        Toast.makeText(this, aviso, Toast.LENGTH_LONG).show();
        new TimePickerDialog(this, (vista, hora, minuto) ->
                binding.etHora.setText(String.format(Locale.getDefault(), "%02d:%02d", hora, minuto)),
                8, 0, true).show();
    }

    // ---------- Guardar ----------

    private void guardar() {
        Medico medico = medicoSeleccionado();
        String fecha = texto(binding.etFecha);
        String hora = texto(binding.etHora);
        String motivo = texto(binding.etMotivo).trim();

        binding.tilFecha.setError(null);
        binding.tilHora.setError(null);
        binding.tilMotivo.setError(null);

        boolean valido = true;
        if (medico == null) {
            Toast.makeText(this, "Selecciona la especialidad y el médico", Toast.LENGTH_SHORT).show();
            valido = false;
        }
        if (fecha.isEmpty()) {
            binding.tilFecha.setError("Selecciona la fecha");
            valido = false;
        }
        if (hora.isEmpty()) {
            binding.tilHora.setError("Selecciona la hora");
            valido = false;
        }
        if (motivo.length() < 5) {
            binding.tilMotivo.setError("Describe brevemente el motivo");
            valido = false;
        }
        if (!valido) {
            return;
        }

        boolean esNueva = citaEditando == null;
        Cita cita = esNueva ? new Cita() : citaEditando;
        if (esNueva) {
            cita.id = UUID.randomUUID().toString(); // el mismo id en Room y en la API
            cita.afiliadoId = Preferencias.uidSesion(this);
            cita.estado = Cita.AGENDADA;
            cita.estadoSync = EstadoSync.PENDIENTE_CREAR;
        } else if (!EstadoSync.PENDIENTE_CREAR.equals(cita.estadoSync)) {
            cita.estadoSync = EstadoSync.PENDIENTE_ACTUALIZAR;
        }
        cita.medicoId = medico.id;
        cita.especialidadId = medico.especialidadId;
        cita.fecha = Cita.fechaApi(fecha);
        cita.hora = hora;
        cita.motivo = motivo;
        cita.actualizado = System.currentTimeMillis();

        AppDatabase.EJECUTOR.execute(() -> {
            CitaDao dao = AppDatabase.get(this).citaDao();
            dao.insertar(cita);                                // 1) local (Room)
            SyncManager.sincronizar(getApplicationContext());  // 2) remoto (API)

            runOnUiThread(() -> {
                Toast.makeText(this, Red.hayInternet(this)
                                ? "Cita guardada. Enviando al servidor..."
                                : "Cita guardada sin conexión. Se sincronizará al volver internet.",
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