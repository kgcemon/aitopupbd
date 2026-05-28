package com.gamebazar.topup.fragments;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.denzcoskun.imageslider.constants.ScaleTypes;
import com.denzcoskun.imageslider.interfaces.ItemClickListener;
import com.denzcoskun.imageslider.models.SlideModel;
import com.gamebazar.topup.R;
import com.gamebazar.topup.adapters.category.CategoryAdapter;
import com.gamebazar.topup.databinding.FragmentHomeBinding;
import com.gamebazar.topup.helper.progress.ProgressDialogHelper;
import com.gamebazar.topup.models.category.Category;
import com.gamebazar.topup.models.product.Product;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.request.RequestHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment  {

    FragmentHomeBinding binding;
    ProgressDialogHelper progressDialogHelper;
    RequestHelper apiHelper;

    public HomeFragment() { }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater);

        // Initialize helpers
        progressDialogHelper = new ProgressDialogHelper();
        apiHelper = new RequestHelper();

        // Load data
        loadData();

        // Refresh button
        binding.refreshBtn.setOnClickListener(v -> loadData());

        // Load banner
        setupBanner();

        return binding.getRoot();
    }

    private void setupBanner() {
        apiHelper.get(ApiHelper.KEY_BANNER, new RequestHelper.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                if (!isAdded()) return;
                binding.getRoot().post(() -> initSlider(response));
            }

            @Override
            public void onFailure(String error) {
                if (!isAdded()) return;
                binding.getRoot().post(() -> Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void initSlider(String response) {
        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray sliderArray = jsonObject.getJSONArray("sliderImages");

            List<SlideModel> slideModels = new ArrayList<>();
            List<String> sliderLinks = new ArrayList<>();

            for (int i = 0; i < sliderArray.length(); i++) {
                JSONObject obj = sliderArray.getJSONObject(i);
                String imageUrl = obj.getString("images_url");
                String link = obj.getString("link");

                slideModels.add(new SlideModel( imageUrl, null));
                sliderLinks.add(link);
            }

            binding.imageSlider.setImageList(slideModels, ScaleTypes.CENTER_CROP);
            binding.imageSlider.setItemClickListener(new ItemClickListener() {
                @Override
                public void onItemSelected(int i) {
                    String url = sliderLinks.get(i);
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                }

                @Override
                public void doubleClick(int i) { }
            });

        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadData() {
        progressDialogHelper.showProgressDialog(requireActivity());
        fetchProducts();
    }

    private void fetchProducts() {
        Log.d("PRODUCT", "url: " + ApiHelper.KEY_PRODUCT);
        apiHelper.get(ApiHelper.KEY_PRODUCT, new RequestHelper.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                if (!isAdded()) return;
                binding.getRoot().post(() -> {
                    Log.d("PRODUCT", "response: " + response);
                    parseJSON(response);
                });
            }

            @Override
            public void onFailure(String error) {
                if (!isAdded()) return;
                binding.getRoot().post(() -> {
                    Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
                    binding.gameRv.setVisibility(GONE);
                    binding.productNameTv.setVisibility(GONE);
                    binding.noDataLi.setVisibility(VISIBLE);
                    progressDialogHelper.dismissProgressDialog();
                });
            }
        });
    }

    private void parseJSON(String response) {
        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray dataArray = jsonObject.getJSONArray("data");

            List<Category> categories = new ArrayList<>();
            boolean hasProducts = false;

            for (int i = 0; i < dataArray.length(); i++) {
                JSONObject categoryObj = dataArray.getJSONObject(i);
                String categoryName = categoryObj.getString("name");
                JSONArray productsArray = categoryObj.getJSONArray("products");

                List<Product> products = new ArrayList<>();
                for (int j = 0; j < productsArray.length(); j++) {
                    JSONObject productObj = productsArray.getJSONObject(j);
                    products.add(new Product(
                            productObj.getInt("id"),
                            productObj.getString("name"),
                            productObj.getString("image"),
                            productObj.getString("slug")
                    ));
                }

                if (!products.isEmpty()) hasProducts = true;

                categories.add(new Category(categoryName, products));
            }

            if (hasProducts) {
                binding.noDataLi.setVisibility(GONE);
                binding.gameRv.setVisibility(VISIBLE);

                CategoryAdapter categoryAdapter = new CategoryAdapter(requireContext(), categories);
                binding.gameRv.setLayoutManager(new LinearLayoutManager(requireContext()));
                binding.gameRv.setAdapter(categoryAdapter);

            } else {
                binding.noDataLi.setVisibility(VISIBLE);
                binding.gameRv.setVisibility(GONE);
            }

            progressDialogHelper.dismissProgressDialog();

        } catch (Exception e) {
            e.printStackTrace();
            binding.noDataLi.setVisibility(VISIBLE);
            binding.gameRv.setVisibility(GONE);
            progressDialogHelper.dismissProgressDialog();
        }
    }

}
