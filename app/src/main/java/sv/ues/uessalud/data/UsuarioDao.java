package sv.ues.uessalud.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Consultas de la tabla usuario. */
@Dao
public interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertar(Usuario usuario);

    @Update
    void actualizar(Usuario usuario);

    @Query("SELECT * FROM usuario WHERE uid = :uid LIMIT 1")
    Usuario buscarPorUid(String uid);

    /** Versión observable: la pantalla se actualiza sola cuando cambia el registro. */
    @Query("SELECT * FROM usuario WHERE uid = :uid LIMIT 1")
    LiveData<Usuario> observarPorUid(String uid);

    @Query("SELECT * FROM usuario WHERE correo = :correo LIMIT 1")
    Usuario buscarPorCorreo(String correo);

    /** Usuarios con cambios que aún no se suben a Firestore. */
    @Query("SELECT * FROM usuario WHERE estadoSync != 'SINCRONIZADO'")
    List<Usuario> pendientes();

    @Query("UPDATE usuario SET estadoSync = 'SINCRONIZADO' WHERE uid = :uid")
    void marcarSincronizado(String uid);
}