package sv.ues.uessalud.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Tabla "usuario": permite iniciar sesión sin internet.
 * La contraseña NUNCA se guarda en texto plano: solo su hash y el salt.
 */
@Entity(tableName = "usuario", indices = {@Index(value = "correo", unique = true)})
public class Usuario {

    @PrimaryKey
    @NonNull
    public String uid = "";        // el mismo id del usuario en la API

    public String correo;
    public String nombre;
    public String rol;             // AFILIADO, MEDICO o ADMIN
    public String passwordHash;    // contraseña cifrada con PBKDF2 (ver util/Seguridad)
    public String salt;
    public String estadoSync;
}