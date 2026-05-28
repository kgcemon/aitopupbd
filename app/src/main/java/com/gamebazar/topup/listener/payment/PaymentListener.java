package com.gamebazar.topup.listener.payment;

import com.gamebazar.topup.models.payment.PaymentMethod;

public interface PaymentListener {
    void onItemClicked (PaymentMethod model);
}
