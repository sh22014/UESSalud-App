package sv.ues.uessalud.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** DAO local del expediente. */
@Dao
public interface ConsultaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertar(Consulta consulta);

    @Query("SELECT * FROM consulta WHERE eliminado = 0 ORDER BY fecha DESC")
    LiveData<List<Consulta>> observarTodas();

    /** AFILIADO: su expediente. MEDICO: las consultas que registró. */
    @Query("SELECT * FROM consulta WHERE eliminado = 0 AND (afiliadoId = :uid "
            + "OR medicoId IN (SELECT id FROM medico WHERE usuarioId = :uid)) "
            + "ORDER BY fecha DESC")
    LiveData<List<Consulta>> observarDeUsuario(String uid);

    @Query("SELECT * FROM consulta WHERE citaId = :citaId AND eliminado = 0 LIMIT 1")
    Consulta buscarPorCita(String citaId);

    @Query("SELECT * FROM consulta WHERE estadoSync != 'SINCRONIZADO'")
    List<Consulta> pendientes();

    @Query("SELECT COUNT(*) FROM consulta WHERE id = :id AND estadoSync != 'SINCRONIZADO'")
    int esPendiente(String id);

    @Query("DELETE FROM consulta WHERE id = :id")
    void eliminarPorId(String id);

    @Query("DELETE FROM consulta")
    void borrarTodas();
}