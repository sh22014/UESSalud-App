package sv.ues.uessalud.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.databinding.ItemMedicoBinding;

/** Lista de médicos con un interruptor para activarlos o desactivarlos. */
public class MedicoAdapter extends RecyclerView.Adapter<MedicoAdapter.ViewHolder> {

    public interface Listener {
        void alCambiarEstado(Medico medico, boolean activo);
    }

    private final List<Medico> medicos = new ArrayList<>();
    private final Map<String, String> especialidades = new HashMap<>();
    private final Listener listener;

    public MedicoAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setMedicos(List<Medico> nuevos) {
        medicos.clear();
        medicos.addAll(nuevos);
        notifyDataSetChanged();
    }

    public void setEspecialidades(Map<String, String> nombres) {
        especialidades.clear();
        especialidades.putAll(nombres);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemMedicoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Medico m = medicos.get(position);
        ItemMedicoBinding b = holder.b;

        String especialidad = especialidades.get(m.especialidadId);
        b.tvNombre.setText(m.nombre);
        b.tvEspecialidad.setText(especialidad != null ? especialidad : "");
        holder.itemView.setAlpha(m.activo ? 1f : 0.6f);

        b.swActivo.setOnCheckedChangeListener(null); // evita avisos al reciclar la fila
        b.swActivo.setChecked(m.activo);
        b.swActivo.setOnCheckedChangeListener((boton, activo) -> listener.alCambiarEstado(m, activo));
    }

    @Override
    public int getItemCount() {
        return medicos.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMedicoBinding b;

        ViewHolder(ItemMedicoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}