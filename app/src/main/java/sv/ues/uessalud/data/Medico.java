package sv.ues.uessalud.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabla "medico": copia local del catálogo de la API (dato maestro). */
@Entity(tableName = "medico")
public class Medico {

    @PrimaryKey
    @NonNull
    public String id = "";

    public String nombre;
    public String especialidadId;
    public String usuarioId;
    public boolean activo;
    public boolean eliminado;
    public long actualizado;

    @NonNull
    @Override
    public String toString() {
        return nombre != null ? nombre : "";
    }
}