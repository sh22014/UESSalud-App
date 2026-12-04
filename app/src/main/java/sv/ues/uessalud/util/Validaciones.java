package sv.ues.uessalud.util;

import android.util.Patterns;

import java.util.regex.Pattern;

/** Reglas de validación que pide el parcial (puntos 2 y 4). */
public final class Validaciones {

    /** Al menos 8 caracteres, solo letras y números, con al menos una letra y un número. */
    private static final Pattern PASSWORD =
            Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,}$");

    private Validaciones() {
    }

    /** El usuario debe tener formato de correo electrónico. */
    public static boolean correoValido(String correo) {
        return correo != null && Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches();
    }

    /** Contraseña de 8 o más caracteres y alfanumérica. */
    public static boolean passwordValida(String password) {
        return password != null && PASSWORD.matcher(password).matches();
    }

    /** Nombre completo de 7 o más caracteres. */
    public static boolean nombreValido(String nombre) {
        return nombre != null && nombre.trim().length() >= 7;
    }
}
