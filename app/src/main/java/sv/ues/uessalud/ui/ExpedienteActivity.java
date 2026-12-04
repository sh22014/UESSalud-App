package sv.ues.uessalud.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.HashMap;
import java.util.Map;

import sv.ues.uessalud.data.AppDatabase;
import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.databinding.ActivityListaBinding;
import sv.ues.uessalud.sync.SyncManager;
import sv.ues.uessalud.util.Preferencias;

/**
 * Expediente médico guardado en Room (funciona sin internet).
 * AFILIADO: sus consultas. MEDICO: las consultas que registró.
 */
public class ExpedienteActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityListaBinding binding = ActivityListaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        boolean esMedico = "MEDICO".equals(Preferencias.rol(this));
        setTitle(esMedico ? "Consultas registradas" : "Mi expediente");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ConsultaAdapter adapter = new ConsultaAdapter();
        binding.rvLista.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLista.setAdapter(adapter);
        binding.tvVacio.setText(esMedico ? "Aún no has registrado consultas."
                : "Tu expediente está vacío.\nAquí aparecerán los diagnósticos de tus consultas.");

        AppDatabase db = AppDatabase.get(this);
        db.consultaDao().observarDeUsuario(Preferencias.uidSesion(this)).observe(this, lista -> {
            adapter.setConsultas(lista);
            binding.tvVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
        db.medicoDao().observarTodos().observe(this, lista -> {
            Map<String, String> nombres = new HashMap<>();
            for (Medico m : lista) {
                nombres.put(m.id, m.nombre);
            }
            adapter.setMedicos(nombres);
        });

        SyncManager.sincronizar(this);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}