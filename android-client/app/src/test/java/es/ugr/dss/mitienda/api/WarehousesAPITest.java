package es.ugr.dss.mitienda.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import es.ugr.dss.mitienda.model.Warehouse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Almacenes precargados en la app (no hay endpoint de almacenes en el servidor). */
@RunWith(RobolectricTestRunner.class)
public class WarehousesAPITest {

    private final WarehousesAPI api = new WarehousesAPI();

    @Test
    public void devuelveLosTresAlmacenesDeGranada() throws Exception {
        List<Warehouse> warehouses = api.getWarehouses().execute().body();

        assertNotNull(warehouses);
        assertEquals(3, warehouses.size());
        for (Warehouse w : warehouses) {
            assertNotNull(w.getId());
            assertFalse(w.getName().isEmpty());
            assertTrue(w.getAddress().contains("Granada"));
            // Todos dentro del área de Granada
            assertTrue(w.getLatitude() > 37.10 && w.getLatitude() < 37.25);
            assertTrue(w.getLongitude() > -3.70 && w.getLongitude() < -3.50);
        }
    }

    @Test
    public void idsDistintos() throws Exception {
        List<Warehouse> warehouses = api.getWarehouses().execute().body();

        assertEquals(3, warehouses.stream().map(Warehouse::getId).distinct().count());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void laListaNoSePuedeModificar() throws Exception {
        api.getWarehouses().execute().body().clear();
    }

    @Test
    public void enqueue_entregaLosAlmacenesEnElHiloPrincipal() {
        AtomicReference<List<Warehouse>> result = new AtomicReference<>();
        AtomicReference<Thread> thread = new AtomicReference<>();

        api.getWarehouses().enqueue(new Callback<List<Warehouse>>() {
            @Override
            public void onResponse(@NonNull Call<List<Warehouse>> call, @NonNull Response<List<Warehouse>> response) {
                result.set(response.body());
                thread.set(Thread.currentThread());
            }

            @Override
            public void onFailure(@NonNull Call<List<Warehouse>> call, @NonNull Throwable t) {
            }
        });

        // Simula una pequeña latencia de red
        assertEquals(null, result.get());
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));

        assertNotNull(result.get());
        assertEquals(3, result.get().size());
        assertEquals(Looper.getMainLooper().getThread(), thread.get());
    }

    @Test
    public void cancelar_noLlamaAlCallback() {
        AtomicReference<Boolean> called = new AtomicReference<>(false);
        Call<List<Warehouse>> call = api.getWarehouses();

        call.enqueue(new Callback<List<Warehouse>>() {
            @Override
            public void onResponse(@NonNull Call<List<Warehouse>> c, @NonNull Response<List<Warehouse>> r) {
                called.set(true);
            }

            @Override
            public void onFailure(@NonNull Call<List<Warehouse>> c, @NonNull Throwable t) {
                called.set(true);
            }
        });
        call.cancel();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));

        assertTrue(call.isCanceled());
        assertFalse(called.get());
    }
}
