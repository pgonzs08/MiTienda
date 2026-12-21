package es.ugr.dss.mitienda.api;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import es.ugr.dss.mitienda.model.Warehouse;
import okhttp3.Request;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WarehousesAPI {

    public Call<List<Warehouse>> getWarehouses() {
        List<Warehouse> mockWarehouses = new ArrayList<>();
        mockWarehouses.add(new Warehouse(
                1L,
                "Almacén Centro Granada",
                "Calle Recogidas, 24, 18005 Granada",
                37.1714,
                -3.6016
        ));
        mockWarehouses.add(new Warehouse(
                2L,
                "Punto de Venta Zaidín",
                "Avenida de América, 12, 18006 Granada",
                37.1592,
                -3.5958
        ));
        mockWarehouses.add(new Warehouse(
                3L,
                "Almacén Norte / Cartuja",
                "Calle Ribera del Beiro, 45, 18012 Granada",
                37.1879,
                -3.6064
        ));

        return new MockCall<>(Collections.unmodifiableList(mockWarehouses));
    }

    private static class MockCall<T> implements Call<T> {
        private final T body;
        private final Handler mainHandler = new Handler(Looper.getMainLooper());
        private boolean canceled = false;
        private boolean executed = false;

        MockCall(T body) {
            this.body = body;
        }

        @Override
        public Response<T> execute() throws IOException {
            executed = true;
            return Response.success(body);
        }

        @Override
        public void enqueue(@NonNull Callback<T> callback) {
            executed = true;
            mainHandler.postDelayed(() -> {
                if (!canceled) {
                    callback.onResponse(this, Response.success(body));
                }
            }, 250);
        }

        @Override
        public boolean isExecuted() {
            return executed;
        }

        @Override
        public void cancel() {
            canceled = true;
            mainHandler.removeCallbacksAndMessages(null);
        }

        @Override
        public boolean isCanceled() {
            return canceled;
        }

        @NonNull
        @Override
        public Call<T> clone() {
            return new MockCall<>(body);
        }

        @NonNull
        @Override
        public Request request() {
            return new Request.Builder()
                    .url("http://mock.local/api/warehouses")
                    .build();
        }

        @NonNull
        @Override
        public Timeout timeout() {
            return new Timeout();
        }
    }
}