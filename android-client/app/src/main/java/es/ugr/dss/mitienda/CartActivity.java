package es.ugr.dss.mitienda;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.api.ProductApi;
import es.ugr.dss.mitienda.api.ProductApi.CartItem;
import es.ugr.dss.mitienda.model.Product;
import es.ugr.dss.mitienda.views.CartItemAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CartActivity extends AppCompatActivity implements CartItemAdapter.OnRemoveClickListener {

    private static final String TAG = "CartActivity";

    private TextView txtCartStatus;
    private RecyclerView recyclerCartItems;
    private TextView txtCartTotal;

    private CartItemAdapter cartAdapter;
    private final List<CartItem> cartItems = new ArrayList<>();

    private Call<List<CartItem>> loadCartCall;
    private Call<Void> removeItemCall;
    private boolean activityDestroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        ApiClient.init(this);

        txtCartStatus = findViewById(R.id.txtCartStatus);
        recyclerCartItems = findViewById(R.id.recyclerCartItems);
        txtCartTotal = findViewById(R.id.txtCartTotal);

        recyclerCartItems.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartItemAdapter(cartItems, this);
        recyclerCartItems.setAdapter(cartAdapter);

        Button btnReturn = findViewById(R.id.btnReturn);
        btnReturn.setOnClickListener(x -> {
            startActivity(new Intent(CartActivity.this, MainActivity.class));
        });

        Button btnCheckout = findViewById(R.id.btnCheckout);
        btnCheckout.setOnClickListener(x -> showCheckoutLoginDialog());

        loadCart();
    }

    private void loadCart() {
        if (loadCartCall != null) {
            loadCartCall.cancel();
        }

        showStatus("Cargando carrito...");
        updateTotal(0.0);

        loadCartCall = ApiClient.getProductApi().getCart();
        loadCartCall.enqueue(new Callback<List<CartItem>>() {
            @Override
            public void onResponse(@NonNull Call<List<CartItem>> call, @NonNull Response<List<CartItem>> response) {
                if (activityDestroyed || isFinishing() || isDestroyed()) {
                    return;
                }

                if (!response.isSuccessful()) {
                    Log.e(TAG, "Error HTTP al cargar el carrito: " + response.code());
                    showStatus("Error al cargar el carrito (" + response.code() + ")");
                    return;
                }

                renderCart(response.body());
            }

            @Override
            public void onFailure(@NonNull Call<List<CartItem>> call, @NonNull Throwable t) {
                if (activityDestroyed || isFinishing() || isDestroyed() || call.isCanceled()) {
                    return;
                }
                Log.e(TAG, "Fallo de red al cargar el carrito", t);
                showStatus("Error de conexión al cargar el carrito.");
            }
        });
    }

    private void renderCart(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            cartAdapter.updateItems(new ArrayList<>());
            updateTotal(0.0);
            showStatus("Tu carrito está vacío.");
            return;
        }

        cartAdapter.updateItems(items);
        txtCartStatus.setVisibility(View.GONE);
        recyclerCartItems.setVisibility(View.VISIBLE);

        double total = 0.0;
        for (CartItem item : items) {
            if (item != null && item.getProduct() != null) {
                total += item.getProduct().getPrice() * item.getQuantity();
            }
        }
        updateTotal(total);
    }

    private void updateTotal(double total) {
        txtCartTotal.setText(String.format(Locale.getDefault(), "Total: %.2f EUR", total));
    }

    private void showStatus(String message) {
        txtCartStatus.setText(message);
        txtCartStatus.setVisibility(View.VISIBLE);
        recyclerCartItems.setVisibility(View.GONE);
    }

    @Override
    public void onRemoveClick(CartItem item, int position) {
        if (item == null || item.getProduct() == null) {
            return;
        }

        Product product = item.getProduct();
        Long productId = product.getId();
        if (productId == null) {
            Toast.makeText(this, "ID de producto no disponible", Toast.LENGTH_SHORT).show();
            return;
        }

        removeItemCall = ApiClient.getProductApi().deleteFromCart(productId);
        removeItemCall.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (activityDestroyed || isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()) {
                    Toast.makeText(CartActivity.this, "Carrito actualizado", Toast.LENGTH_SHORT).show();
                    loadCart();
                } else {
                    Log.e(TAG, "Error HTTP al quitar producto: " + response.code());
                    Toast.makeText(CartActivity.this, "No se pudo actualizar (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (activityDestroyed || isFinishing() || isDestroyed() || call.isCanceled()) {
                    return;
                }
                Log.e(TAG, "Fallo de red al quitar producto", t);
                Toast.makeText(CartActivity.this, "Error de conexión al actualizar el carrito", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        activityDestroyed = true;
        super.onDestroy();
        if (loadCartCall != null) {
            loadCartCall.cancel();
        }
        if (removeItemCall != null) {
            removeItemCall.cancel();
        }
    }

    protected void showCheckoutLoginDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_checkout_login, null);
        EditText edtUser = dialogView.findViewById(R.id.edtDialogUsername);
        EditText edtPass = dialogView.findViewById(R.id.edtDialogPassword);
        ProgressBar progress = dialogView.findViewById(R.id.progressDialogCheckout);
        TextView txtResult = dialogView.findViewById(R.id.txtCheckoutResult);
        Button btnCancel = dialogView.findViewById(R.id.btnDialogCancel);
        Button btnSubmit = dialogView.findViewById(R.id.btnDialogSubmitLogin);

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            String username = edtUser.getText().toString().trim();
            String password = edtPass.getText().toString();

            if (username.isEmpty()) {
                edtUser.setError("Introduce tu usuario");
                edtUser.requestFocus();
                return;
            }
            if (password.isEmpty()) {
                edtPass.setError("Introduce tu contraseña");
                edtPass.requestFocus();
                return;
            }

            btnSubmit.setEnabled(false);
            btnCancel.setEnabled(false);
            edtUser.setEnabled(false);
            edtPass.setEnabled(false);
            progress.setVisibility(View.VISIBLE);
            txtResult.setVisibility(View.GONE);

            ProductApi.LoginRequest loginRequest = new ProductApi.LoginRequest(username, password);
            ApiClient.getProductApi().login(loginRequest).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                    if (activityDestroyed || isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (!response.isSuccessful()) {
                        progress.setVisibility(View.GONE);
                        btnSubmit.setEnabled(true);
                        btnCancel.setEnabled(true);
                        edtUser.setEnabled(true);
                        edtPass.setEnabled(true);

                        txtResult.setVisibility(View.VISIBLE);
                        txtResult.setText(response.code() == 401
                                ? "Credenciales incorrectas."
                                : "Error al iniciar sesión (" + response.code() + ")");
                        return;
                    }

                    if (ApiClient.getSessionManager() != null) {
                        ApiClient.getSessionManager().saveSession(username, null);
                    }

                    executeCheckoutInDialog(progress, txtResult, btnCancel, btnSubmit);
                }

                @Override
                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    if (activityDestroyed || isFinishing() || isDestroyed()) {
                        return;
                    }
                    Log.e(TAG, "Error en login de checkout", t);
                    progress.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    btnCancel.setEnabled(true);
                    edtUser.setEnabled(true);
                    edtPass.setEnabled(true);
                    txtResult.setVisibility(View.VISIBLE);
                    txtResult.setText("Error de conexión al iniciar sesión.");
                }
            });
        });

        dialog.show();
    }

    private void executeCheckoutInDialog(
            ProgressBar progress,
            TextView txtResult,
            Button btnCancel,
            Button btnSubmit) {

        ApiClient.getProductApi().checkout().enqueue(new Callback<Double>() {
            @Override
            public void onResponse(@NonNull Call<Double> call, @NonNull Response<Double> response) {
                if (activityDestroyed || isFinishing() || isDestroyed()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                btnCancel.setEnabled(true);

                if (!response.isSuccessful() || response.body() == null) {
                    btnSubmit.setEnabled(true);
                    txtResult.setVisibility(View.VISIBLE);
                    txtResult.setText("Error en checkout (" + response.code() + ")");
                    return;
                }

                double total = response.body();
                btnSubmit.setVisibility(View.GONE);
                txtResult.setVisibility(View.VISIBLE);
                txtResult.setText(String.format(Locale.getDefault(),
                        "Checkout completado. Total: %.2f EUR", total));
                loadCart();
            }

            @Override
            public void onFailure(@NonNull Call<Double> call, @NonNull Throwable t) {
                if (activityDestroyed || isFinishing() || isDestroyed()) {
                    return;
                }
                Log.e(TAG, "Error en POST /api/checkout", t);
                progress.setVisibility(View.GONE);
                btnCancel.setEnabled(true);
                btnSubmit.setEnabled(true);
                txtResult.setVisibility(View.VISIBLE);
                txtResult.setText("Error de conexión al realizar el checkout.");
            }
        });
    }
}
