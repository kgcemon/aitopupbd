package com.gamebazar.topup.adapters.item;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gamebazar.topup.R;
import com.gamebazar.topup.databinding.ItemPackageBinding;
import com.gamebazar.topup.listener.item.ItemListener;
import com.gamebazar.topup.models.item.ProductItem;

import java.util.List;

/** "Select Recharge" grid — same states as the website: idle, selected (tick), out of stock. */
public class ItemsAdapter extends RecyclerView.Adapter<ItemsAdapter.ItemViewHolder> {

    private final List<ProductItem> items;
    private final Context context;
    private final ItemListener listener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public ItemsAdapter(Context context, List<ProductItem> items, ItemListener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_package, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, @SuppressLint("RecyclerView") int position) {
        ProductItem item = items.get(position);
        ItemPackageBinding b = holder.binding;
        b.nameTV.setText(item.name);
        b.prieTv.setText("৳" + formatTaka(item.price));

        boolean selected = position == selectedPosition && !item.outOfStock;
        if (item.outOfStock) {
            b.optionBox.setBackgroundResource(R.drawable.bg_option_disabled);
            b.optionBox.setAlpha(0.6f);
            b.radioDot.setBackgroundResource(R.drawable.bg_dot_gray);
            b.radioCheck.setVisibility(View.GONE);
            b.prieTv.setTextColor(0xFF9CA3AF);
            b.outOfStockTv.setVisibility(View.VISIBLE);
        } else {
            b.optionBox.setBackgroundResource(selected ? R.drawable.bg_option_selected : R.drawable.bg_option_normal);
            b.optionBox.setAlpha(1f);
            b.radioDot.setBackgroundResource(selected ? R.drawable.bg_dot_primary : R.drawable.bg_dot_gray);
            b.radioCheck.setVisibility(selected ? View.VISIBLE : View.GONE);
            b.prieTv.setTextColor(0xFF1650C2);
            b.outOfStockTv.setVisibility(View.GONE);
        }

        b.optionBox.setOnClickListener(item.outOfStock ? null : v -> {
            int previous = selectedPosition;
            selectedPosition = holder.getBindingAdapterPosition();
            if (previous != RecyclerView.NO_POSITION) notifyItemChanged(previous);
            notifyItemChanged(selectedPosition);
            if (listener != null) listener.onItemClicked(item);
        });
        b.optionBox.setClickable(!item.outOfStock);
    }

    private static String formatTaka(double price) {
        return price == Math.floor(price) ? String.valueOf((long) price) : String.format(java.util.Locale.US, "%.2f", price);
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        final ItemPackageBinding binding;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = ItemPackageBinding.bind(itemView);
        }
    }
}
