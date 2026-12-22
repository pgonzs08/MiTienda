package es.ugr.dss.mitienda;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.api.ProductApi.ProductResponse;
import es.ugr.dss.mitienda.model.PageInfo;
import es.ugr.dss.mitienda.model.Product;
import es.ugr.dss.mitienda.navigation.BottomNavigation;
import es.ugr.dss.mitienda.views.PaginationController;
import es.ugr.dss.mitienda.views.ProductAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Catálogo de productos, paginado con los botones «Anterior» y «Siguiente».
 *
 * Cada página se pide al servidor con GET /api/products?page=N&size=PAGE_SIZE. El bloque
 * {@code page} de la respuesta dice si hay página anterior o siguiente: en la primera
 * página «Anterior» está deshabilitado y en la última lo está «Siguiente»
 * (ver {@link PaginationController}).
 */
public class MainActivity extends AppCompatActivity {

    /** Productos por página. */
    @VisibleForTesting
    static final int PAGE_SIZE = 10;

    private static final String STATE_PAGE = "catalog_page";

    private TextView txtStatus;
    private RecyclerView recyclerProducts;
    private PaginationController pagination;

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
        pagination = new PaginationController(
                findViewById(R.id.prevPage),
                findViewById(R.id.nextPage),
                findViewById(R.id.txtPageIndicator),
                this::loadPage);

        BottomNavigation.setup(this, R.id.nav_catalog);

        if (savedInstanceState != null) {
            pagination.setCurrentPage(savedInstanceState.getInt(STATE_PAGE, 0));
        }
        loadPage(pagination.getCurrentPage());
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        // Al volver de otra pantalla (p. ej. gestión de productos) el catálogo puede haber cambiado
        loadPage(pagination.getCurrentPage());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, pagination.getCurrentPage());
    }

    private void loadPage(int page) {
        if (page < 0) {
            return;
        }
        if (productsCall != null) {
            productsCall.cancel();
        }

        pagination.onLoadStarted(page);

        productsCall = ApiClient.getProductApi().getProductsPage(page, PAGE_SIZE);
        productsCall.enqueue(new Callback<ProductResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<ProductResponse> call,
                    @NonNull Response<ProductResponse> response) {

                if (isGone()) {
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
                    onPageFailed("Error al cargar productos (" + response.code() + ")");
                    return;
                }

                ProductResponse body = response.body();
                if (body == null || body.getProducts() == null) {
                    android.util.Log.e("LoadProducts", "Respuesta exitosa pero response.body() o getProducts() es null");
                    onPageFailed("No se pudieron leer los productos del servidor.");
                    return;
                }

                List<Product> products = body.getProducts();
                PageInfo pageInfo = body.getPage() != null
                        ? body.getPage()
                        : PageInfo.single(products.size());

                // La página pedida ya no existe (se han borrado productos): ir a la última
                int redirect = pagination.onPageLoaded(pageInfo);
                if (redirect != PaginationController.NO_REDIRECT) {
                    loadPage(redirect);
                    return;
                }
                renderProducts(products);
            }

            @Override
            public void onFailure(
                    @NonNull Call<ProductResponse> call,
                    @NonNull Throwable t) {

                if (isGone() || call.isCanceled()) {
                    return;
                }

                String cause = (t.getMessage() != null) ? t.getMessage() : t.getClass().getSimpleName();
                android.util.Log.e("LoadProducts", "Fallo en llamada: " + t.getClass().getName() + " - " + cause, t);
                onPageFailed("Error de conexión al cargar productos.");
            }
        });
    }

    /** Si falla la carga se sigue en la página anterior, con los botones como estaban. */
    private void onPageFailed(String message) {
        pagination.onLoadFailed();
        showStatus(message);
    }

    private void renderProducts(List<Product> products) {
        if (products == null || products.isEmpty()) {
            showStatus("No hay productos disponibles.");
            return;
        }

        txtStatus.setVisibility(View.GONE);
        recyclerProducts.setVisibility(View.VISIBLE);
        recyclerProducts.setAdapter(new ProductAdapter(products));
        recyclerProducts.scrollToPosition(0);
    }

    private void showStatus(String message) {
        txtStatus.setText(message);
        txtStatus.setVisibility(View.VISIBLE);
        recyclerProducts.setVisibility(View.GONE);
    }

    private boolean isGone() {
        return activityDestroyed || isFinishing() || isDestroyed();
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
