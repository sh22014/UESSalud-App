package sv.ues.uessalud.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/** DAO local de especialidades. */
@Dao
public interface EspecialidadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertarTodas(List<Especialidad> especialidades);

    @Query("SELECT * FROM especialidad WHERE activo = 1 AND eliminado = 0 ORDER BY nombre")
    LiveData<List<Especialidad>> observarActivas();

    @Query("SELECT * FROM especialidad WHERE activo = 1 AND eliminado = 0 ORDER BY nombre")
    List<Especialidad> activas();

    @Query("SELECT * FROM especialidad")
    LiveData<List<Especialidad>> observarTodas();
}
