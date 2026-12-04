package sv.ues.uessalud.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Tabla "cita" (dato transaccional). Los campos se llaman igual que en la API,
 * así Gson convierte directo el JSON de la API en un objeto Cita.
 * El id es un UUID: es el mismo en el teléfono y en el servidor.
 */
@Entity(tableName = "cita")
public class Cita {

    public static final String AGENDADA = "AGENDADA";
    public static final String CANCELADA = "CANCELADA";
    public static final String ATENDIDA = "ATENDIDA";

    @PrimaryKey
    @NonNull
    public String id = "";

    public String afiliadoId;
    public String medicoId;
    public String especialidadId;
    public String fecha;        // yyyy-MM-dd (igual que la API)
    public String hora;         // HH:mm
    public String motivo;
    public String estado;       // AGENDADA, CANCELADA o ATENDIDA
    public boolean eliminado;
    public long actualizado;
    public String
            estadoSync;   // ver EstadoSync (solo existe en el teléfono)

    /** 2026-12-03 -> 03/12/2026 (para mostrar). */
    public static String fechaVisible(String fechaApi) {
        if (fechaApi == null || fechaApi.length() != 10) {
            return fechaApi != null ? fechaApi : "";
        }
        return fechaApi.substring(8, 10) + "/" + fechaApi.substring(5, 7) + "/" + fechaApi.substring(0, 4);
    }

    /** 03/12/2026 -> 2026-12-03 (para guardar y enviar a la API). */
    public static String fechaApi(String fechaVisible) {
        if (fechaVisible == null || fechaVisible.length() != 10) {
            return fechaVisible;
        }
        return fechaVisible.substring(6, 10) + "-" + fechaVisible.substring(3, 5) + "-" + fechaVisible.substring(0, 2);
    }
}