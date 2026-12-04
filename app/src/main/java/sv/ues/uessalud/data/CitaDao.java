package sv.ues.uessalud.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** DAO local de citas (CRUD en Room). */
@Dao
public interface CitaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertar(Cita cita);

    @Update
    void actualizar(Cita cita);

    /** ADMIN: todas las citas guardadas en el teléfono. */
    @Query("SELECT * FROM cita WHERE eliminado = 0 ORDER BY fecha DESC, hora DESC")
    LiveData<List<Cita>> observarTodas();

    /** AFILIADO: sus citas. MEDICO: las de su agenda. Funciona sin internet. */
    @Query("SELECT * FROM cita WHERE eliminado = 0 AND (afiliadoId = :uid "
            + "OR medicoId IN (SELECT id FROM medico WHERE usuarioId = :uid)) "
            + "ORDER BY fecha DESC, hora DESC")
    LiveData<List<Cita>> observarDeUsuario(String uid);

    @Query("SELECT * FROM cita WHERE id = :id LIMIT 1")
    Cita buscarPorId(String id);

    @Query("DELETE FROM cita WHERE id = :id")
    void eliminarPorId(String id);

    @Query("SELECT * FROM cita WHERE estadoSync != 'SINCRONIZADO'")
    List<Cita> pendientes();

    @Query("SELECT COUNT(*) FROM cita WHERE id = :id AND estadoSync != 'SINCRONIZADO'")
    int esPendiente(String id);

    @Query("DELETE FROM cita")
    void borrarTodas();
}