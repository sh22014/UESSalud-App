package sv.ues.uessalud.data;

/** Estados de sincronización de un registro local con la API. */
public final class EstadoSync {

    public static final String SINCRONIZADO = "SINCRONIZADO";                 // igual que en el servidor
    public static final String PENDIENTE_CREAR = "PENDIENTE_CREAR";           // nuevo, falta subirlo
    public static final String PENDIENTE_ACTUALIZAR = "PENDIENTE_ACTUALIZAR"; // editado, falta subirlo
    public static final String PENDIENTE_CANCELAR = "PENDIENTE_CANCELAR";     // cancelado, falta avisar a la API
    public static final String PENDIENTE_ELIMINAR = "PENDIENTE_ELIMINAR";     // (se conserva por compatibilidad)

    private EstadoSync() {
    }
}