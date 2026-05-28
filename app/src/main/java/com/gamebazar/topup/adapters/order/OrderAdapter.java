package com.gamebazar.topup.adapters.order;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gamebazar.topup.R;
import com.gamebazar.topup.models.order.OrderModel;

import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    private Context context;
    private List<OrderModel> orderList;

    public OrderAdapter(Context context, List<OrderModel> orderList) {
        this.context = context;
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.order_item, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        OrderModel order = orderList.get(position);

        holder.itemNameTv.setText(order.getItem().getName());
        holder.totalTv.setText("Total: ৳" + order.getTotal());
        holder.statusTv.setText("Status: " + order.getStatus());
        holder.paymentMethodTv.setText(order.getPaymentMethod().getMethod());
        holder.dateTv.setText("Date: " + order.getCreatedAt().substring(0, 10));
        holder.tranctonTv.setText("Transaction ID: "+order.getTransactionId());
        holder.numberTV.setText("Number: "+order.getNumber());
        holder.orderIdTv.setText("Order ID: "+String.valueOf(order.getId()));

        switch (order.getStatus()) {
            case "hold":
                holder.statusTv.setTextColor(ContextCompat.getColor(context, R.color.yellow));
                break;
            case "processing":
                holder.statusTv.setTextColor(ContextCompat.getColor(context, R.color.aas));
                break;
            case "delivered":
                holder.statusTv.setTextColor(ContextCompat.getColor(context, R.color.green));
                break;
            case "cancelled":
                holder.statusTv.setTextColor(ContextCompat.getColor(context, R.color.red));
                break;
            default:
                holder.statusTv.setTextColor(ContextCompat.getColor(context, R.color.black));
                break;
        }

        Glide.with(context)
                .load(order.getPaymentMethod().getIcon())
                .placeholder(R.drawable.placeholder)
                .into(holder.paymentIcon);
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView itemNameTv, totalTv, statusTv, paymentMethodTv, dateTv, tranctonTv, numberTV, orderIdTv;
        ImageView paymentIcon;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            itemNameTv = itemView.findViewById(R.id.itemNameTv);
            totalTv = itemView.findViewById(R.id.totalTv);
            statusTv = itemView.findViewById(R.id.statusTv);
            paymentMethodTv = itemView.findViewById(R.id.paymentMethodTv);
            dateTv = itemView.findViewById(R.id.dateTv);
            paymentIcon = itemView.findViewById(R.id.paymentIcon);
            numberTV = itemView.findViewById(R.id.numberTv);
            tranctonTv = itemView.findViewById(R.id.trancTv);
            orderIdTv = itemView.findViewById(R.id.orderIdTv);
        }
    }
}

