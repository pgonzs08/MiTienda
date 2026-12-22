package es.ugr.dss.mitienda;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.api.ProductApi;
import es.ugr.dss.mitienda.api.ProductApi.CurrentUser;
import es.ugr.dss.mitienda.api.ProductApi.ProductResponse;
import es.ugr.dss.mitienda.model.PageInfo;
import es.ugr.dss.mitienda.model.Product;
import es.ugr.dss.mitienda.navigation.BottomNavigation;
import es.ugr.dss.mitienda.views.AdminProductAdapter;
import es.ugr.dss.mitienda.views.PaginationController;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Gestión de productos, solo para personal autorizado (rol ADMIN).
 *
 * Flujo:
 *  1. Comprueba la sesión con GET /api/auth/me.
 *  2. Si no hay sesión, muestra el formulario de login (POST /api/auth/login).
 *  3. Si el usuario es ADMIN, muestra el formulario de alta (POST /api/products)
 *     y la lista de productos con opción de eliminar (DELETE /api/products/{id}).
 *     La lista va por páginas, igual que el catálogo (ver {@link PaginationController}).
 *  4. Si no es ADMIN, o el servidor responde 401/403, muestra el error correspondiente.
 *
 * El servidor es quien decide los permisos: la comprobación del rol en la app solo
 * sirve para mostrar la interfaz adecuada.
 */
public class ProductManagementActivity extends AppCompatActivity
        implements AdminProductAdapter.OnDeleteClickListener {

    private static final String TAG = "ProductManagement";

    /** Productos por página. */
    @VisibleForTesting
    static final int PAGE_SIZE = 10;

    private static final String STATE_PAGE = "management_page";

    private ProgressBar progress;
    private TextView txtMessage;
    private View sectionLogin;
    private View sectionManagement;
    private EditText edtUsername;
    private EditText edtPassword;
    private Button btnLogin;
    private TextView txtAdminUser;
    private EditText edtProductName;
    private EditText edtProductPrice;
    private Button btnAddProduct;
    private AdminProductAdapter adapter;
    private PaginationController pagination;
    private Call<ProductResponse> productsCall;

    private boolean activityDestroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_management);

        ApiClient.init(this);

        progress = findViewById(R.id.progressManagement);
        txtMessage = findViewById(R.id.txtManagementMessage);
        sectionLogin = findViewById(R.id.sectionLogin);
        sectionManagement = findViewById(R.id.sectionManagement);
        edtUsername = findViewById(R.id.edtAdminUsername);
        edtPassword = findViewById(R.id.edtAdminPassword);
        btnLogin = findViewById(R.id.btnAdminLogin);
        txtAdminUser = findViewById(R.id.txtAdminUser);
        edtProductName = findViewById(R.id.edtProductName);
        edtProductPrice = findViewById(R.id.edtProductPrice);
        btnAddProduct = findViewById(R.id.btnAddProduct);

        RecyclerView recycler = findViewById(R.id.recyclerAdminProducts);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminProductAdapter(this);
        recycler.setAdapter(adapter);

        BottomNavigation.setup(this, R.id.nav_management);

        pagination = new PaginationController(
                findViewById(R.id.prevPage),
                findViewById(R.id.nextPage),
                findViewById(R.id.txtPageIndicator),
                this::loadPage);
        if (savedInstanceState != null) {
            pagination.setCurrentPage(savedInstanceState.getInt(STATE_PAGE, 0));
        }

        btnLogin.setOnClickListener(v -> submitLogin());
        btnAddProduct.setOnClickListener(v -> submitNewProduct());

        checkSession();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, pagination.getCurrentPage());
    }

    @Override
    protected void onDestroy() {
        activityDestroyed = true;
        super.onDestroy();
        if (productsCall != null) {
            productsCall.cancel();
        }
    }

    private boolean isGone() {
        return activityDestroyed || isFinishing() || isDestroyed();
    }

    // ---------------------------------------------------------------------
    // Autenticación y autorización
    // ---------------------------------------------------------------------

    /** Pregunta al servidor quién es el usuario de la sesión actual. */
    private void checkSession() {
        setLoading(true);
        showMessage(getString(R.string.management_checking_session));

        ApiClient.getProductApi().getCurrentUser().enqueue(new Callback<CurrentUser>() {
            @Override
            public void onResponse(@NonNull Call<CurrentUser> call, @NonNull Response<CurrentUser> response) {
                if (isGone()) {
                    return;
                }
                setLoading(false);

                if (response.code() == 401) {
                    showLogin(null);
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    showLogin(getString(R.string.management_error_format, response.code()));
                    return;
                }
                onUserResolved(response.body());
            }

            @Override
            public void onFailure(@NonNull Call<CurrentUser> call, @NonNull Throwable t) {
                if (isGone()) {
                    return;
                }
                Log.e(TAG, "Error en GET /api/auth/me", t);
                setLoading(false);
                showLogin(getString(R.string.management_connection_error));
            }
        });
    }

    private void submitLogin() {
        String username = edtUsername.getText().toString().trim();
        String password = edtPassword.getText().toString();

        if (username.isEmpty()) {
            edtUsername.setError(getString(R.string.login_username_placeholder));
            edtUsername.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            edtPassword.setError(getString(R.string.login_password_placeholder));
            edtPassword.requestFocus();
            return;
        }

        setLoading(true);
        btnLogin.setEnabled(false);
        hideMessage();

        ProductApi.LoginRequest request = new ProductApi.LoginRequest(username, password);
        ApiClient.getProductApi().login(request).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (isGone()) {
                    return;
                }
                btnLogin.setEnabled(true);

                if (!response.isSuccessful()) {
                    setLoading(false);
                    showMessage(response.code() == 401
                            ? getString(R.string.management_invalid_credentials)
                            : getString(R.string.management_error_format, response.code()));
                    return;
                }

                edtPassword.setText("");
                if (ApiClient.getSessionManager() != null) {
                    ApiClient.getSessionManager().saveSession(username, null);
                }
                // Tras iniciar sesión, el servidor dice qué rol tiene el usuario
                checkSession();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isGone()) {
                    return;
                }
                Log.e(TAG, "Error en POST /api/auth/login", t);
                setLoading(false);
                btnLogin.setEnabled(true);
                showMessage(getString(R.string.management_connection_error));
            }
        });
    }

    private void onUserResolved(@NonNull CurrentUser user) {
        if (!user.isAdmin()) {
            // Usuario autenticado pero sin permisos: no se muestra la gestión
            sectionManagement.setVisibility(View.GONE);
            showLogin(getString(R.string.management_not_authorized));
            return;
        }

        sectionLogin.setVisibility(View.GONE);
        sectionManagement.setVisibility(View.VISIBLE);
        hideMessage();
        txtAdminUser.setText(getString(R.string.management_logged_as_format,
                user.getUsername(), user.getRole()));
        loadPage(pagination.getCurrentPage());
    }

    private void showLogin(String message) {
        sectionManagement.setVisibility(View.GONE);
        sectionLogin.setVisibility(View.VISIBLE);
        if (message != null) {
            showMessage(message);
        } else {
            hideMessage();
        }
    }

    /**
     * Trata las respuestas 401 y 403 de las operaciones de gestión.
     * @return true si la respuesta era de autorización y ya se ha mostrado el error.
     */
    private boolean handleAuthError(int code) {
        if (code == 401) {
            showLogin(getString(R.string.management_session_expired));
            return true;
        }
        if (code == 403) {
            showLogin(getString(R.string.management_not_authorized));
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------------
    // Gestión de productos
    // ---------------------------------------------------------------------

    /** Carga una página de productos (GET /api/products?page=N&size=PAGE_SIZE). */
    private void loadPage(int page) {
        if (productsCall != null) {
            productsCall.cancel();
        }
        setLoading(true);
        pagination.onLoadStarted(page);

        productsCall = ApiClient.getProductApi().getProductsPage(page, PAGE_SIZE);
        productsCall.enqueue(new Callback<ProductResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProductResponse> call, @NonNull Response<ProductResponse> response) {
                if (isGone()) {
                    return;
                }
                setLoading(false);

                if (!response.isSuccessful() || response.body() == null) {
                    pagination.onLoadFailed();
                    showMessage(getString(R.string.management_error_format, response.code()));
                    return;
                }

                List<Product> products = response.body().getProducts();
                PageInfo pageInfo = response.body().getPage() != null
                        ? response.body().getPage()
                        : PageInfo.single(products != null ? products.size() : 0);

                // La página ya no existe (p. ej. se borró su último producto): ir a la última
                int redirect = pagination.onPageLoaded(pageInfo);
                if (redirect != PaginationController.NO_REDIRECT) {
                    loadPage(redirect);
                    return;
                }

                adapter.updateProducts(products);
                if (products == null || products.isEmpty()) {
                    showMessage(getString(R.string.management_empty));
                } else {
                    hideMessage();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductResponse> call, @NonNull Throwable t) {
                if (isGone() || call.isCanceled()) {
                    return;
                }
                Log.e(TAG, "Error en GET /api/products", t);
                setLoading(false);
                pagination.onLoadFailed();
                showMessage(getString(R.string.management_connection_error));
            }
        });
    }

    private void submitNewProduct() {
        String name = edtProductName.getText().toString().trim();

        if (name.isEmpty()) {
            edtProductName.setError(getString(R.string.management_name_required));
            edtProductName.requestFocus();
            return;
        }

        Double parsedPrice = parsePrice(edtProductPrice.getText().toString());
        if (parsedPrice == null) {
            edtProductPrice.setError(getString(R.string.management_price_invalid));
            edtProductPrice.requestFocus();
            return;
        }
        double price = parsedPrice;

        setLoading(true);
        btnAddProduct.setEnabled(false);
        hideMessage();

        ProductApi.ProductRequest request = new ProductApi.ProductRequest(name, price);
        ApiClient.getProductApi().createProduct(request).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (isGone()) {
                    return;
                }
                setLoading(false);
                btnAddProduct.setEnabled(true);

                if (response.isSuccessful()) {
                    Toast.makeText(ProductManagementActivity.this,
                            getString(R.string.management_product_added_format, name),
                            Toast.LENGTH_SHORT).show();
                    edtProductName.setText("");
                    edtProductPrice.setText("");
                    // El producto nuevo va al final del catálogo: mostrar esa página
                    loadPage(pagination.pageForNewItem());
                } else if (!handleAuthError(response.code())) {
                    showMessage(response.code() == 400
                            ? getString(R.string.management_invalid_data)
                            : getString(R.string.management_error_format, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isGone()) {
                    return;
                }
                Log.e(TAG, "Error en POST /api/products", t);
                setLoading(false);
                btnAddProduct.setEnabled(true);
                showMessage(getString(R.string.management_connection_error));
            }
        });
    }

    /**
     * Interpreta el precio escrito por el usuario. Acepta coma o punto decimal.
     *
     * @return el precio, o null si no es un número finito mayor o igual que 0
     */
    @Nullable
    static Double parsePrice(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().replace(',', '.');
        if (normalized.isEmpty()) {
            return null;
        }
        double price;
        try {
            price = Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            return null;
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
            return null;
        }
        return price;
    }

    @Override
    public void onDeleteClick(Product product) {
        if (product == null || product.getId() == null) {
            Toast.makeText(this, "ID de producto no disponible", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = product.getName() != null ? product.getName() : "Producto";
        new AlertDialog.Builder(this)
                .setTitle(R.string.management_confirm_delete_title)
                .setMessage(getString(R.string.management_confirm_delete_format, name))
                .setNegativeButton(R.string.login_cancel, null)
                .setPositiveButton(R.string.management_delete, (d, w) -> deleteProduct(product.getId(), name))
                .show();
    }

    private void deleteProduct(Long id, String name) {
        setLoading(true);
        hideMessage();

        ApiClient.getProductApi().deleteProduct(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (isGone()) {
                    return;
                }
                setLoading(false);

                if (response.isSuccessful()) {
                    Toast.makeText(ProductManagementActivity.this,
                            getString(R.string.management_product_deleted_format, name),
                            Toast.LENGTH_SHORT).show();
                    loadPage(pagination.getCurrentPage());
                } else if (response.code() == 404) {
                    // Ya no existe (p. ej. lo borró otro administrador): refrescar la lista
                    loadPage(pagination.getCurrentPage());
                } else if (!handleAuthError(response.code())) {
                    showMessage(getString(R.string.management_error_format, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isGone()) {
                    return;
                }
                Log.e(TAG, "Error en DELETE /api/products/" + id, t);
                setLoading(false);
                showMessage(getString(R.string.management_connection_error));
            }
        });
    }

    // ---------------------------------------------------------------------
    // Utilidades de interfaz
    // ---------------------------------------------------------------------

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showMessage(String message) {
        txtMessage.setText(message);
        txtMessage.setVisibility(View.VISIBLE);
    }

    private void hideMessage() {
        txtMessage.setVisibility(View.GONE);
    }
}
