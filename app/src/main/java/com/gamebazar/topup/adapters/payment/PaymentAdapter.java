package com.gamebazar.topup.adapters.payment;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gamebazar.topup.R;
import com.gamebazar.topup.databinding.ItemPaymentBinding;
import com.gamebazar.topup.listener.payment.PaymentListener;
import com.gamebazar.topup.models.payment.PaymentMethod;

import java.util.List;

public class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.PaymentViewHolder> {

    private Context context;
    private List<PaymentMethod> paymentList;
    private PaymentListener listener;
    private int selectedPosition = -1; // Track selected item

    public PaymentAdapter(Context context, List<PaymentMethod> paymentList, PaymentListener listener) {
        this.context = context;
        this.paymentList = paymentList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPaymentBinding binding = ItemPaymentBinding.inflate(LayoutInflater.from(context), parent, false);
        return new PaymentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, @SuppressLint("RecyclerView") int position) {
        PaymentMethod payment = paymentList.get(position);

        holder.binding.titleTv.setText(payment.getMethod());

        // Load icon
        Glide.with(context)
                .load(payment.getIcon())
                .placeholder(R.drawable.bkash) // fallback image
                .into(holder.binding.catImg);

        // Highlight selected item
        if (selectedPosition == position) {
            holder.binding.bkashLi.setBackgroundResource(R.drawable.bg_selected); // highlighted background
        } else {
            holder.binding.bkashLi.setBackgroundResource(R.drawable.bg_normal); // default background
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            // Update selected position
            int previousPosition = selectedPosition;
            selectedPosition = position;
            notifyItemChanged(previousPosition); // reset previous
            notifyItemChanged(selectedPosition); // highlight current
            listener.onItemClicked(payment);
        });
    }

    @Override
    public int getItemCount() {
        return paymentList.size();
    }

    static class PaymentViewHolder extends RecyclerView.ViewHolder {
        ItemPaymentBinding binding;
        public PaymentViewHolder(@NonNull ItemPaymentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

