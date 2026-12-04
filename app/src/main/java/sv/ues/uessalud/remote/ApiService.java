package sv.ues.uessalud.remote;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import sv.ues.uessalud.data.Cita;
import sv.ues.uessalud.data.Consulta;
import sv.ues.uessalud.data.Medico;
import sv.ues.uessalud.remote.Modelos.CambiosResponse;
import sv.ues.uessalud.remote.Modelos.CitaRequest;
import sv.ues.uessalud.remote.Modelos.ConsultaRequest;
import sv.ues.uessalud.remote.Modelos.LoginRequest;
import sv.ues.uessalud.remote.Modelos.MedicoRequest;
import sv.ues.uessalud.remote.Modelos.RegistroRequest;
import sv.ues.uessalud.remote.Modelos.TokenResponse;

/**
 * DAO remoto: cada método es un servicio de la API REST.
 * (El DAO local son las interfaces de Room: CitaDao, MedicoDao, etc.)
 */
public interface ApiService {

    // ---------- Autenticación ----------

    @POST("api/auth/login")
    Call<TokenResponse> login(@Body LoginRequest datos);

    @POST("api/auth/registro")
    Call<TokenResponse> registro(@Body RegistroRequest datos);

    // ---------- Sincronización y catálogo ----------

    @GET("api/sync")
    Call<CambiosResponse> sync(@Query("desde") long desde);

    @GET("api/disponibilidad")
    Call<List<String>> disponibilidad(@Query("medicoId") String medicoId, @Query("fecha") String fecha);

    // ---------- Citas ----------

    @POST("api/citas")
    Call<Cita> agendar(@Body CitaRequest datos);

    @PUT("api/citas/{id}")
    Call<Cita> reprogramar(@Path("id") String id, @Body CitaRequest datos);

    @PUT("api/citas/{id}/cancelar")
    Call<Cita> cancelar(@Path("id") String id);

    // ---------- Expediente ----------

    @POST("api/consultas")
    Call<Consulta> registrarConsulta(@Body ConsultaRequest datos);

    // ---------- Administración ----------

    @GET("api/admin/medicos")
    Call<List<Medico>> adminMedicos();

    @POST("api/admin/medicos")
    Call<Medico> adminCrearMedico(@Body MedicoRequest datos);

    @PUT("api/admin/medicos/{id}/estado")
    Call<Medico> adminEstadoMedico(@Path("id") String id, @Query("activo") boolean activo);
}