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
import sv.ues.uessalud.data.EstadoSync;
import sv.ues.uessalud.databinding.ItemCitaBinding;

/** Dibuja cada cita de la lista con su estado (agendada, cancelada, atendida o pendiente). */
public class CitaAdapter extends RecyclerView.Adapter<CitaAdapter.ViewHolder> {

    public interface Listener {
        void alTocar(Cita cita);

        void alMantenerPresionado(Cita cita);
    }

    private final List<Cita> citas = new ArrayList<>();
    private final Map<String, String> especialidades = new HashMap<>(); // id -> nombre
    private final Map<String, String> medicos = new HashMap<>();        // id -> nombre
    private final Listener listener;

    public CitaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setCitas(List<Cita> nuevas) {
        citas.clear();
        citas.addAll(nuevas);
        notifyDataSetChanged();
    }

    public void setEspecialidades(Map<String, String> nombres) {
        especialidades.clear();
        especialidades.putAll(nombres);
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
        ItemCitaBinding b = ItemCitaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(b);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Cita cita = citas.get(position);
        ItemCitaBinding b = holder.b;

        String especialidad = especialidades.get(cita.especialidadId);
        String medico = medicos.get(cita.medicoId);
        b.tvEspecialidad.setText(especialidad != null ? especialidad : "Especialidad");
        b.tvMedico.setText(medico != null ? medico : "");
        b.tvFechaHora.setText(Cita.fechaVisible(cita.fecha) + "  ·  " + cita.hora);
        b.tvMotivo.setText(cita.motivo);

        // Estado de la cita y de la sincronización
        if (!EstadoSync.SINCRONIZADO.equals(cita.estadoSync)) {
            b.tvEstado.setText("⏳ Pendiente de sincronizar");
            b.tvEstado.setTextColor(0xFFE65100);
        } else if (Cita.CANCELADA.equals(cita.estado)) {
            b.tvEstado.setText("✕ Cancelada");
            b.tvEstado.setTextColor(0xFFB71C1C);
        } else if (Cita.ATENDIDA.equals(cita.estado)) {
            b.tvEstado.setText("✓ Atendida");
            b.tvEstado.setTextColor(0xFF1565C0);
        } else {
            b.tvEstado.setText("● Agendada");
            b.tvEstado.setTextColor(0xFF2E7D32);
        }
        holder.itemView.setAlpha(Cita.CANCELADA.equals(cita.estado) ? 0.6f : 1f);

        holder.itemView.setOnClickListener(v -> listener.alTocar(cita));
        holder.itemView.setOnLongClickListener(v -> {
            listener.alMantenerPresionado(cita);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return citas.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemCitaBinding b;

        ViewHolder(ItemCitaBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}