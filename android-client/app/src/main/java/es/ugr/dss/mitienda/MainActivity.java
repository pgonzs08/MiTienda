package es.ugr.dss.mitienda;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.api.ProductApi.ProductResponse;
import es.ugr.dss.mitienda.model.Product;
import es.ugr.dss.mitienda.views.ProductAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private TextView txtStatus;
    private RecyclerView recyclerProducts;
    private Call<ProductResponse> productsCall;
    private boolean activityDestroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ApiClient.init(this);

        txtStatus = findViewById(R.id.txtStatus);
        recyclerProducts = findViewById(R.id.recyclerProducts);
        recyclerProducts.setLayoutManager(new LinearLayoutManager(this));

        Button btnViewCart = findViewById(R.id.btnViewCart);
        btnViewCart.setOnClickListener(x -> {
            startActivity(new Intent(MainActivity.this, CartActivity.class));
        });

        Button btnViewMaps = findViewById(R.id.btnViewMaps);
        btnViewMaps.setOnClickListener(x -> {
            startActivity(new Intent(MainActivity.this, MapsActivity.class));
        });
        txtStatus.setText(R.string.catalog_loading);
        txtStatus.setVisibility(View.VISIBLE);

        loadProducts();
    }

    private void loadProducts() {
        productsCall = ApiClient.getProductApi().getProducts();
        productsCall.enqueue(new Callback<ProductResponse>() {

            @Override
            public void onResponse(
                    Call<ProductResponse> call,
                    Response<ProductResponse> response) {

                if (activityDestroyed || isFinishing() || isDestroyed()) {
                    return;
                }

                if (!response.isSuccessful()) {
                    String details = "Error HTTP " + response.code() + " (" + response.message() + ")";
                    if (response.errorBody() != null) {
                        try {
                            details += ": " + response.errorBody().string();
                        } catch (java.io.IOException ignored) {
                        }
                    }
                    android.util.Log.e("LoadProducts", details);
                    showStatus("Error al cargar productos (" + response.code() + ")");
                    return;
                }

                ProductResponse body = response.body();
                if (body == null || body.getProducts() == null) {
                    android.util.Log.e("LoadProducts", "Respuesta exitosa pero response.body() o getProducts() es null");
                    showStatus("No se pudieron leer los productos del servidor.");
                    return;
                }

                renderProducts(body.getProducts());
            }

            @Override
            public void onFailure(
                    Call<ProductResponse> call,
                    Throwable t) {

                if (activityDestroyed || isFinishing() || isDestroyed() || call.isCanceled()) {
                    return;
                }

                String cause = (t.getMessage() != null) ? t.getMessage() : t.getClass().getSimpleName();
                android.util.Log.e("LoadProducts", "Fallo en llamada: " + t.getClass().getName() + " - " + cause, t);
                showStatus("Error de conexión al cargar productos.");
            }
        });
    }

    private void renderProducts(List<Product> products) {
        if (products == null || products.isEmpty()) {
            showStatus("No hay productos disponibles.");
            return;
        }

        txtStatus.setVisibility(View.GONE);
        recyclerProducts.setVisibility(View.VISIBLE);
        recyclerProducts.setAdapter(new ProductAdapter(products));
    }

    private void showStatus(String message) {
        txtStatus.setText(message);
        txtStatus.setVisibility(View.VISIBLE);
        recyclerProducts.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        activityDestroyed = true;
        super.onDestroy();
        if (productsCall != null) {
            productsCall.cancel();
        }
    }
}