package com.gamebazar.topup.fragments;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.gamebazar.topup.R;
import com.gamebazar.topup.adapters.order.OrderAdapter;
import com.gamebazar.topup.databinding.FragmentMyOrderBinding;
import com.gamebazar.topup.db.PreferenceManager;
import com.gamebazar.topup.helper.progress.ProgressDialogHelper;
import com.gamebazar.topup.models.order.OrderModel;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.common.Constants;
import com.gamebazar.topup.utilities.request.RequestHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;


public class MyOrderFragment extends Fragment {

    FragmentMyOrderBinding binding;
    private ProgressDialogHelper progressDialogHelper;
    private RequestHelper requestHelper;
    private String DEVICE_ID = null;
    private List<OrderModel> list;
    private OrderAdapter adapter;

    public MyOrderFragment() {
        // Required empty public constructor
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentMyOrderBinding.inflate(inflater);

        //init db
        PreferenceManager preferenceManager = new PreferenceManager(requireActivity());

        //get data
        DEVICE_ID = preferenceManager.getString(Constants.KEY_DEVICE_ID);

        //init helper
        progressDialogHelper = new ProgressDialogHelper();
        requestHelper = new RequestHelper();

        if (DEVICE_ID != null){
            //load data
            loadData();
            //refresh data
            binding.refreshBtn.setOnClickListener(v -> loadData());
        } else {
            //refresh data
            binding.refreshBtn.setOnClickListener(v -> Toast.makeText(requireContext(), "Something is wrong!", Toast.LENGTH_SHORT).show());
        }




        return binding.getRoot();
    }

    private void fetchData() {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", DEVICE_ID);
            String json = jsonObject.toString();

            requestHelper.post(ApiHelper.KEY_GET_ORDER, json, new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    if (!isAdded()) return;
                    binding.getRoot().post(() -> {
                        Log.d("MY_ORDER", "response: "+response);
                        parseData(response);
                        progressDialogHelper.dismissProgressDialog();
                    });
                }

                @Override
                public void onFailure(String error) {
                    if (!isAdded()) return;
                    binding.getRoot().post(() -> {
                        Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
                        Log.e("MY_ORDER", "error: "+error);
                        binding.noDataLi.setVisibility(VISIBLE);
                        binding.gameRv.setVisibility(GONE);
                        progressDialogHelper.dismissProgressDialog();
                    });
                }
            });
        } catch (Exception e){
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            binding.noDataLi.setVisibility(VISIBLE);
            binding.gameRv.setVisibility(GONE);
        }
    }

    private void parseData(String response) {
        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray dataArray = jsonObject.getJSONArray("data");

            for (int i = 0; i < dataArray.length(); i++) {
                JSONObject obj = dataArray.getJSONObject(i);

                OrderModel order = new OrderModel();
                order.setId(obj.getInt("id"));
                order.setName(obj.getString("name"));
                order.setTotal(obj.getInt("total"));
                order.setCustomerData(obj.getString("customer_data"));
                order.setStatus(obj.getString("status"));
                order.setTransactionId(obj.getString("transaction_id"));
                order.setNumber(obj.getString("number"));
                order.setCreatedAt(obj.getString("created_at"));

                // Payment method
                JSONObject paymentObj = obj.getJSONObject("payment_method");
                OrderModel.PaymentMethod pm = new OrderModel.PaymentMethod();
                pm.setId(paymentObj.getInt("id"));
                pm.setIcon(paymentObj.getString("icon"));
                pm.setMethod(paymentObj.getString("method"));
                order.setPaymentMethod(pm);

                // Item
                JSONObject itemObj = obj.getJSONObject("item");
                OrderModel.Item item = new OrderModel.Item();
                item.setId(itemObj.getInt("id"));
                item.setName(itemObj.getString("name"));
                item.setPrice(itemObj.getInt("price"));
                order.setItem(item);

                list.add(order);
            }

            if (!list.isEmpty()){
                binding.noDataLi.setVisibility(GONE);
                binding.gameRv.setVisibility(VISIBLE);
                adapter.notifyDataSetChanged();
            } else {
                binding.noDataLi.setVisibility(VISIBLE);
                binding.gameRv.setVisibility(GONE);
            }

        } catch (Exception e) {
            e.printStackTrace();
            binding.noDataLi.setVisibility(VISIBLE);
            binding.gameRv.setVisibility(GONE);
        }

    }

    private void loadData() {
        progressDialogHelper.showProgressDialog(requireActivity());
        //init rv
        binding.gameRv.setHasFixedSize(true);
        binding.gameRv.setLayoutManager(new LinearLayoutManager(requireContext()));

        //init list
        list = new ArrayList<>();

        //init adapter
        adapter = new OrderAdapter(requireContext(), list);

        //set adapter
        binding.gameRv.setAdapter(adapter);

        fetchData();

    }

    @Override
    public void onDestroyView() {
        // Don't leave this tab's loader stuck on screen if the user switches away mid-request.
        progressDialogHelper.dismissProgressDialog();
        super.onDestroyView();
    }
}