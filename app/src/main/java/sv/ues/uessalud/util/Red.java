package sv.ues.uessalud.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/** Indica si el teléfono tiene conexión a internet en este momento. */
public final class Red {

    private Red() {
    }

    public static boolean hayInternet(Context context) {
        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network red = cm.getActiveNetwork();
        if (red == null) {
            return false; // por ejemplo, en modo avión
        }
        NetworkCapabilities capacidades = cm.getNetworkCapabilities(red);
        return capacidades != null
                && capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}