package com.gamebazar.topup.adapters.product;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gamebazar.topup.R;
import com.gamebazar.topup.activity.purchase.PurchaseActivity;
import com.gamebazar.topup.models.product.Product;
import com.gamebazar.topup.utilities.api.ApiHelper;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private Context context;
    private List<Product> products;

    public ProductAdapter(Context context, List<Product> products) {
        this.context = context;
        this.products = products;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position);
        holder.productName.setText(product.getName());
        Glide.with(context).load(ApiHelper.KEY_IMAGE_URL + product.getImage())
                .placeholder(R.drawable.placeholder)
                .into(holder.productImage);
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, PurchaseActivity.class);
            intent.putExtra("slug", product.getSlug());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView productImage;
        TextView productName;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.itemImageIv);
            productName = itemView.findViewById(R.id.itemNameTv);
        }
    }
}
