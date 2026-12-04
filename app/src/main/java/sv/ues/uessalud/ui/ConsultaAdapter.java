package sv.ues.uessalud.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.databinding.ItemConsultaBinding;

/** Dibuja cada consulta del expediente. */
public class ConsultaAdapter extends RecyclerView.Adapter<ConsultaAdapter.ViewHolder> {

    private final List<Consulta> consultas = new ArrayList<>();
    private final Map<String, String> medicos = new HashMap<>();

    public void setConsultas(List<Consulta> nuevas) {
        consultas.clear();
        consultas.addAll(nuevas);
        notifyDataSetChanged();
    }

    public void setMedicos(Map<String, String> nombres) {
        medicos.clear();
        medicos.putAll(nombres);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemConsultaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Consulta c = consultas.get(position);
        ItemConsultaBinding b = holder.b;

        String medico = medicos.get(c.medicoId);
        b.tvFecha.setText(Cita.fechaVisible(c.fecha));
        b.tvMedico.setText(medico != null ? "Atendido por " + medico : "");
        b.tvDiagnostico.setText("Diagnóstico: " + c.diagnostico);
        b.tvTratamiento.setText("Tratamiento: " + vacio(c.tratamiento));
        b.tvNotas.setText("Notas: " + vacio(c.notas));

        boolean sincronizada = EstadoSync.SINCRONIZADO.equals(c.estadoSync);
        b.tvEstado.setText(sincronizada ? "✓ Sincronizado" : "⏳ Pendiente");
        b.tvEstado.setTextColor(sincronizada ? 0xFF2E7D32 : 0xFFE65100);
    }

    private String vacio(String texto) {
        return texto == null || texto.trim().isEmpty() ? "—" : texto;
    }

    @Override
    public int getItemCount() {
        return consultas.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemConsultaBinding b;

        ViewHolder(ItemConsultaBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}