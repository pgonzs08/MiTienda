package es.ugr.dss.mitienda.navigation;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import es.ugr.dss.mitienda.CartActivity;
import es.ugr.dss.mitienda.MainActivity;
import es.ugr.dss.mitienda.MapsActivity;
import es.ugr.dss.mitienda.ProductManagementActivity;
import es.ugr.dss.mitienda.R;

/**
 * Barra de navegación inferior común a todas las pantallas.
 *
 * El catálogo (MainActivity) es la raíz de la pila. Las demás secciones se abren
 * encima de él y se sustituyen entre sí, de modo que la pila es como mucho
 * [Catálogo, sección actual] y el botón «atrás» vuelve siempre al catálogo.
 */
public final class BottomNavigation {

    private BottomNavigation() {
    }

    /**
     * Engancha la barra {@code R.id.bottomNavigation} de la actividad.
     *
     * @param activity       actividad que contiene la barra
     * @param selectedItemId elemento del menú que corresponde a esa actividad
     */
    public static void setup(@NonNull Activity activity, @IdRes int selectedItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);
        if (nav == null) {
            return;
        }

        // Marcar la sección actual antes de poner el listener para no lanzar una navegación
        nav.setSelectedItemId(selectedItemId);

        nav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == selectedItemId) {
                return true;
            }
            Class<? extends Activity> destination = destinationFor(itemId);
            if (destination == null) {
                return false;
            }
            activity.startActivity(intentFor(activity, destination));
            if (!(activity instanceof MainActivity)) {
                activity.finish();
            }
            // false: la barra de esta pantalla sigue marcando su propia sección
            return false;
        });
        // Pulsar la sección en la que ya se está no hace nada
        nav.setOnItemReselectedListener(item -> {
        });
    }

    /** Actividad a la que lleva cada elemento del menú, o null si no es un elemento de navegación. */
    @Nullable
    public static Class<? extends Activity> destinationFor(@IdRes int itemId) {
        if (itemId == R.id.nav_catalog) {
            return MainActivity.class;
        } else if (itemId == R.id.nav_warehouses) {
            return MapsActivity.class;
        } else if (itemId == R.id.nav_cart) {
            return CartActivity.class;
        } else if (itemId == R.id.nav_management) {
            return ProductManagementActivity.class;
        }
        return null;
    }

    @NonNull
    static Intent intentFor(@NonNull Activity from, @NonNull Class<? extends Activity> destination) {
        Intent intent = new Intent(from, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        if (destination == MainActivity.class) {
            // Reutilizar el catálogo que ya está en la pila (conserva la página actual)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        return intent;
    }
}
