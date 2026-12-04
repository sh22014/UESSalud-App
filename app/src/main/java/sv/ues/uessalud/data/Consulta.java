package sv.ues.uessalud.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabla "consulta": el expediente médico (diagnóstico, tratamiento y notas). */
@Entity(tableName = "consulta")
public class Consulta {

    @PrimaryKey
    @NonNull
    public String id = "";

    public String citaId;
    public String afiliadoId;
    public String medicoId;
    public String fecha;        // yyyy-MM-dd
    public String diagnostico;
    public String tratamiento;
    public String notas;
    public boolean eliminado;
    public long actualizado;
    public String estadoSync;   // ver EstadoSync
}