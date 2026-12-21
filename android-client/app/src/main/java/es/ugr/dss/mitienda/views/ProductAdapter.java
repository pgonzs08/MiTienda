package es.ugr.dss.mitienda.views;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

import es.ugr.dss.mitienda.R;
import es.ugr.dss.mitienda.model.Product;
import es.ugr.dss.mitienda.api.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private static final String TAG = "ProductAdapter";
    private final List<Product> products;

    public ProductAdapter(List<Product> products) {
        this.products = products;
    }

    @Override
    public int getItemCount() {
        return products != null ? products.size() : 0;
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        final TextView txtName;
        final TextView txtPrice;
        final Button btnAddToCart;

        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            txtName = itemView.findViewById(R.id.txtProductName);
            txtPrice = itemView.findViewById(R.id.txtProductPrice);
            btnAddToCart = itemView.findViewById(R.id.btnAddToCart);
        }
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position);
        String name = product.getName() != null ? product.getName() : "Producto sin nombre";

        holder.txtName.setText(name);
        holder.txtPrice.setText(String.format(
                Locale.getDefault(),
                "%.2f EUR",
                product.getPrice()
        ));

        holder.btnAddToCart.setOnClickListener(v -> {
            Context context = v.getContext();
            Long productId = product.getId();

            if (productId == null) {
                Toast.makeText(context, "ID de producto no disponible", Toast.LENGTH_SHORT).show();
                return;
            }

            holder.btnAddToCart.setEnabled(false);

            ApiClient.getProductApi().addToCart(productId).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                    holder.btnAddToCart.setEnabled(true);
                    if (response.isSuccessful()) {
                        Toast.makeText(context, name + " añadido al carrito", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.e(TAG, "Error HTTP al añadir al carrito: " + response.code());
                        Toast.makeText(context, "No se pudo añadir (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    holder.btnAddToCart.setEnabled(true);
                    if (call.isCanceled()) {
                        return;
                    }
                    Log.e(TAG, "Fallo de red al añadir al carrito", t);
                    Toast.makeText(context, "Error de conexión al añadir al carrito", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}