package es.ugr.dss.mitienda.views;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

import es.ugr.dss.mitienda.R;
import es.ugr.dss.mitienda.api.ProductApi.CartItem;
import es.ugr.dss.mitienda.model.Product;

public class CartItemAdapter extends RecyclerView.Adapter<CartItemAdapter.CartItemViewHolder> {

    public interface OnRemoveClickListener {
        void onRemoveClick(CartItem item, int position);
    }

    private final List<CartItem> items;
    private final OnRemoveClickListener removeClickListener;

    public CartItemAdapter(List<CartItem> items, OnRemoveClickListener removeClickListener) {
        this.items = items;
        this.removeClickListener = removeClickListener;
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class CartItemViewHolder extends RecyclerView.ViewHolder {
        final TextView txtProductName;
        final TextView txtProductDetails;
        final Button btnRemoveItem;

        CartItemViewHolder(@NonNull View itemView) {
            super(itemView);
            txtProductName = itemView.findViewById(R.id.txtCartProductName);
            txtProductDetails = itemView.findViewById(R.id.txtCartProductDetails);
            btnRemoveItem = itemView.findViewById(R.id.btnRemoveItem);
        }
    }

    @NonNull
    @Override
    public CartItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);
        return new CartItemViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull CartItemViewHolder holder, int position) {
        CartItem item = items.get(position);
        if (item == null) {
            return;
        }

        Product product = item.getProduct();
        String name = (product != null && product.getName() != null)
                ? product.getName()
                : "Producto sin nombre";
        double price = product != null ? product.getPrice() : 0.0;
        int quantity = item.getQuantity();
        double subtotal = price * quantity;

        holder.txtProductName.setText(name);
        holder.txtProductDetails.setText(String.format(
                Locale.getDefault(),
                "Cant.: %d · %.2f EUR (Subtotal: %.2f EUR)",
                quantity,
                price,
                subtotal
        ));

        holder.btnRemoveItem.setOnClickListener(v -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION && removeClickListener != null) {
                removeClickListener.onRemoveClick(items.get(currentPosition), currentPosition);
            }
        });
    }

    public void updateItems(List<CartItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }
}