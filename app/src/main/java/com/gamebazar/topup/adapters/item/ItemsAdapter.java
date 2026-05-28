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

public class ItemsAdapter extends RecyclerView.Adapter<ItemsAdapter.ItemViewHolder> {

    private List<ProductItem> items;
    private Context context;
    private int selectedPosition = RecyclerView.NO_POSITION;

    private ItemListener listener;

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
        holder.setData(item);

        if (selectedPosition == position) {
            holder.itemView.setBackgroundResource(R.drawable.bg_selected);
        } else {
            holder.itemView.setBackgroundResource(R.drawable.bg_normal);
        }

        holder.itemView.setOnClickListener(v -> {
            int previousPosition = selectedPosition;
            selectedPosition = position;

            // notify old and new position to redraw
            notifyItemChanged(previousPosition);
            notifyItemChanged(selectedPosition);

            if (listener != null) {
                listener.onItemClicked(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        if (items != null){
            return items.size();
        } else {
            return 0;
        }

    }

    class ItemViewHolder extends RecyclerView.ViewHolder {
        ItemPackageBinding binding;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = ItemPackageBinding.bind(itemView);
        }
        void setData (ProductItem item) {
            binding.nameTV.setText(item.name);
            // double price → string
            double price = item.price;
            java.text.DecimalFormat df = new java.text.DecimalFormat("#");
            String formattedPrice = df.format(price);

            binding.prieTv.setText("BDT "+formattedPrice);
        }

    }
}

