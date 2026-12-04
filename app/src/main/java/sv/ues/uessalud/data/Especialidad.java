package sv.ues.uessalud.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabla "especialidad": copia local del catálogo de la API (dato maestro). */
@Entity(tableName = "especialidad")
public class Especialidad {

    @PrimaryKey
    @NonNull
    public String id = "";

    public String nombre;
    public String descripcion;
    public boolean activo;
    public boolean eliminado;
    public long actualizado;

    /** Lo que se muestra en los Spinner. */
    @NonNull
    @Override
    public String toString() {
        return nombre != null ? nombre : "";
    }
}