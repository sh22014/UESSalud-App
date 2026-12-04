package sv.ues.uessalud.remote;

import java.util.List;

import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.Especialidad;
import sv.ues.uessalud.data.Medico;

/**
 * Objetos que se envían y se reciben de la API (se convierten a JSON con Gson).
 * Los nombres de los campos son iguales a los de la API.
 */
public final class Modelos {

    private Modelos() {
    }

    /** POST /api/auth/login */
    public static class LoginRequest {
        public String correo;
        public String password;

        public LoginRequest(String correo, String password) {
            this.correo = correo;
            this.password = password;
        }
    }

    /** POST /api/auth/registro */
    public static class RegistroRequest {
        public String correo;
        public String nombre;
        public String password;
        public String carnet;

        public RegistroRequest(String correo, String nombre, String password, String carnet) {
            this.correo = correo;
            this.nombre = nombre;
            this.password = password;
            this.carnet = carnet;
        }
    }

    /** Respuesta del login y del registro. */
    public static class TokenResponse {
        public String token;
        public long expiraEn;
        public String usuarioId;
        public String nombre;
        public String correo;
        public String rol;
    }

    /** POST /api/citas y PUT /api/citas/{id} */
    public static class CitaRequest {
        public String id;
        public String medicoId;
        public String fecha;   // yyyy-MM-dd
        public String hora;    // HH:mm
        public String motivo;

        public CitaRequest(String id, String medicoId, String fecha, String hora, String motivo) {
            this.id = id;
            this.medicoId = medicoId;
            this.fecha = fecha;
            this.hora = hora;
            this.motivo = motivo;
        }
    }

    /** POST /api/consultas */
    public static class ConsultaRequest {
        public String id;
        public String citaId;
        public String diagnostico;
        public String tratamiento;
        public String notas;

        public ConsultaRequest(String id, String citaId, String diagnostico, String tratamiento, String notas) {
            this.id = id;
            this.citaId = citaId;
            this.diagnostico = diagnostico;
            this.tratamiento = tratamiento;
            this.notas = notas;
        }
    }

    /** POST /api/admin/medicos */
    public static class MedicoRequest {
        public String nombre;
        public String correo;
        public String especialidadId;

        public MedicoRequest(String nombre, String correo, String especialidadId) {
            this.nombre = nombre;
            this.correo = correo;
            this.especialidadId = especialidadId;
        }
    }

    /** Respuesta de GET /api/sync: lo que cambió desde la última sincronización. */
    public static class CambiosResponse {
        public long servidorTiempo;
        public List<Especialidad> especialidades;
        public List<Medico> medicos;
        public List<Cita> citas;
        public List<Consulta> consultas;
    }

    /** Cuerpo de los errores de la API (se usa "message"). */
    public static class ErrorResponse {
        public int status;
        public String message;
    }
}