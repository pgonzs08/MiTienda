package es.ugr.dss.mitienda.views;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import es.ugr.dss.mitienda.R;
import es.ugr.dss.mitienda.model.Product;

/**
 * Lista de productos de la pantalla de gestión, con un botón para eliminar cada uno.
 */
public class AdminProductAdapter extends RecyclerView.Adapter<AdminProductAdapter.AdminProductViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(Product product);
    }

    private final List<Product> products = new ArrayList<>();
    private final OnDeleteClickListener deleteClickListener;

    public AdminProductAdapter(OnDeleteClickListener deleteClickListener) {
        this.deleteClickListener = deleteClickListener;
    }

    static class AdminProductViewHolder extends RecyclerView.ViewHolder {
        final TextView txtName;
        final TextView txtPrice;
        final Button btnDelete;

        AdminProductViewHolder(@NonNull View itemView) {
            super(itemView);
            txtName = itemView.findViewById(R.id.txtAdminProductName);
            txtPrice = itemView.findViewById(R.id.txtAdminProductPrice);
            btnDelete = itemView.findViewById(R.id.btnDeleteProduct);
        }
    }

    @NonNull
    @Override
    public AdminProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_product, parent, false);
        return new AdminProductViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminProductViewHolder holder, int position) {
        Product product = products.get(position);
        String name = product.getName() != null ? product.getName() : "Producto sin nombre";

        holder.txtName.setText(name);
        holder.txtPrice.setText(String.format(Locale.getDefault(), "%.2f EUR", product.getPrice()));
        holder.btnDelete.setOnClickListener(v -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION && deleteClickListener != null) {
                deleteClickListener.onDeleteClick(products.get(currentPosition));
            }
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    public void updateProducts(List<Product> newProducts) {
        products.clear();
        if (newProducts != null) {
            products.addAll(newProducts);
        }
        notifyDataSetChanged();
    }
}
