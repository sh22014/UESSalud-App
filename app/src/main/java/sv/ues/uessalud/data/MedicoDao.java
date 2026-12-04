package sv.ues.uessalud.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** DAO local de médicos. */
@Dao
public interface MedicoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodos(List<Medico> medicos);

    @Query("SELECT * FROM medico WHERE especialidadId = :especialidadId "
            + "AND activo = 1 AND eliminado = 0 ORDER BY nombre")
    List<Medico> activosPorEspecialidad(String especialidadId);

    @Query("SELECT * FROM medico")
    LiveData<List<Medico>> observarTodos();

    /** Id del médico que corresponde a un usuario con rol MEDICO (null si no es médico). */
    @Query("SELECT id FROM medico WHERE usuarioId = :usuarioId LIMIT 1")
    String idDeUsuario(String usuarioId);
}
