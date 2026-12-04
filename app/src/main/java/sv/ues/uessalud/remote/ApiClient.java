package sv.ues.uessalud.remote;

import android.content.Context;

import com.google.gson.Gson;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import sv.ues.uessalud.util.Preferencias;

/**
 * Crea el cliente Retrofit que se comunica con la API.
 * A cada petición le agrega el token: "Authorization: Bearer ...".
 */
public final class ApiClient {

    /**
     * Dirección de la API. Debe terminar en "/".
     * - En la red local: la IP de tu computadora (comando ipconfig), por ejemplo http://192.168.1.15:8080/
     * - En la nube: la IP pública del servidor, por ejemplo http://20.30.40.50:8080/
     */
    public static final String BASE_URL = "http://192.168.1.106:8080/";

    private static ApiService servicio;

    private ApiClient() {
    }

    public static synchronized ApiService get(Context context) {
        if (servicio == null) {
            Context app = context.getApplicationContext();

            OkHttpClient cliente = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request original = chain.request();
                        String token = Preferencias.token(app);
                        if (token == null || token.isEmpty()) {
                            return chain.proceed(original);
                        }
                        Request conToken = original.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                        return chain.proceed(conToken);
                    })
                    .build();

            servicio = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(cliente)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
        }
        return servicio;
    }

    /** Lee el mensaje de error que manda la API (campo "message"). */
    public static String mensajeError(Response<?> respuesta) {
        try {
            if (respuesta.errorBody() != null) {
                Modelos.ErrorResponse error = new Gson().fromJson(
                        respuesta.errorBody().charStream(), Modelos.ErrorResponse.class);
                if (error != null && error.message != null && !error.message.isEmpty()) {
                    return error.message;
                }
            }
        } catch (Exception ignorado) {
            // si el cuerpo no es JSON se usa el mensaje genérico
        }
        return "Error " + respuesta.code() + " del servidor";
    }
}