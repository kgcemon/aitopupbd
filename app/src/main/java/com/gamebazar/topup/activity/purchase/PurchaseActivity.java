package com.gamebazar.topup.activity.purchase;

import static android.view.View.VISIBLE;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.bumptech.glide.Glide;
import com.gamebazar.topup.R;
import com.gamebazar.topup.adapters.item.ItemsAdapter;
import com.gamebazar.topup.adapters.payment.PaymentAdapter;
import com.gamebazar.topup.databinding.ActivityPurchaseBinding;
import com.gamebazar.topup.db.PreferenceManager;
import com.gamebazar.topup.helper.progress.ProgressDialogHelper;
import com.gamebazar.topup.listener.item.ItemListener;
import com.gamebazar.topup.listener.payment.PaymentListener;
import com.gamebazar.topup.models.item.ProductItem;
import com.gamebazar.topup.models.payment.PaymentMethod;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.common.Constants;
import com.gamebazar.topup.utilities.request.RequestHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PurchaseActivity extends AppCompatActivity implements ItemListener, PaymentListener {
    ActivityPurchaseBinding binding;
    private String slug;
    private ProgressDialogHelper progressDialogHelper;
    private RequestHelper requestHelper;
    private int SELECTED = 0;
    private String METHOD, NUMBER, PRODUCT_NAME, PRODUCT_IMAGE = null;
    private String itemId, packageProduct, pId, transId, number, playerId = null;
    private String DEVICE_ID, FCM_TOKEN = null;
    List<ProductItem> itemList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        /*EdgeToEdge.enable(this);*/
        binding = ActivityPurchaseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
       /* ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });*/

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            getWindow().setStatusBarColor(Color.parseColor("#FFFFFFFF"));
        }

        //back btn
        binding.backImg.setOnClickListener(v -> finish());
        this.getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                binding.backImg.performClick();
            }
        });

        //inti helper
        progressDialogHelper = new ProgressDialogHelper();
        requestHelper = new RequestHelper();

        //inti db
        PreferenceManager preferenceManager = new PreferenceManager(PurchaseActivity.this);

        //get data
        slug = getIntent().getStringExtra(Constants.KEY_SLUG);
        DEVICE_ID = preferenceManager.getString(Constants.KEY_DEVICE_ID);
        FCM_TOKEN = preferenceManager.getString(Constants.KEY_FCM_TOKEN);

        //check data and set data
        if (slug != null && DEVICE_ID != null && FCM_TOKEN != null) {
            binding.catTv.setText("" + slug);
            binding.submitBtn.setEnabled(false);
            binding.submitBtn.setAlpha(0.5f);
            loadData();
            binding.numberTv.setOnClickListener(v -> {
                if (SELECTED > 0 && METHOD != null && NUMBER != null) {
                    try {
                        //copy number
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        ClipData clip = ClipData.newPlainText("label", NUMBER);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(PurchaseActivity.this, METHOD + " number copied successfully.", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(PurchaseActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(PurchaseActivity.this, "Please select any number", Toast.LENGTH_SHORT).show();
                }

            });
        } else {
            Toast.makeText(this, "Something is wrong!", Toast.LENGTH_SHORT).show();
            finish();
        }

    }

    private void loadData() {
        try {
            progressDialogHelper.showProgressDialog(PurchaseActivity.this);
            requestHelper.get(ApiHelper.KEY_PRODUCT_INFO + "/" + slug, new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    runOnUiThread(() -> setupPurchasePage(response));
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(PurchaseActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                        progressDialogHelper.dismissProgressDialog();
                    });
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupPurchasePage(String response) {
        try {
            JSONObject dataObj = new JSONObject(response).getJSONObject("data");

            // Set cover image
            PRODUCT_IMAGE = ApiHelper.KEY_IMAGE_URL + dataObj.getString("cover_image");
            Glide.with(this)
                    .load(PRODUCT_IMAGE)
                    .placeholder(R.drawable.placeholder)
                    .into(binding.catImg);

            // Set name & short description
            pId = String.valueOf(dataObj.getInt("id"));
            binding.slugTv.setText(dataObj.getString("name"));
            binding.serverTv.setText(dataObj.getString("short_description"));
            // Set input hint
            binding.nameTv.setText("১. " + dataObj.getString("input_name"));
            binding.playerIdEd.setHint("Enter " + dataObj.getString("input_name"));

            // Set items in RecyclerView
            JSONArray itemsArray = dataObj.getJSONArray("items");
            for (int i = 0; i < itemsArray.length(); i++) {
                JSONObject itemObj = itemsArray.getJSONObject(i);
                itemList.add(new ProductItem(
                        itemObj.getInt("id"),
                        itemObj.getString("name"),
                        itemObj.getDouble("price"),
                        itemObj.optString("denom", "")
                ));
            }

            ItemsAdapter adapter = new ItemsAdapter(this, itemList, this);
            binding.priceRv.setLayoutManager(new GridLayoutManager(this, 2));
            binding.priceRv.setAdapter(adapter);

            //dismiss progress
            binding.submitBtn.setAlpha(1f);
            binding.submitBtn.setEnabled(true);

            //show payment method
            showMethod();

            // Purchase button
            binding.submitBtn.setOnClickListener(v -> {
                playerId = Objects.requireNonNull(binding.playerIdEd.getText()).toString().trim();
                transId = Objects.requireNonNull(binding.transEd.getText()).toString().trim();
                number = Objects.requireNonNull(binding.numberEd.getText()).toString().trim();
                if (playerId.isEmpty()) {
                    try {
                        Toast.makeText(this, "Enter " + dataObj.getString("input_name"), Toast.LENGTH_SHORT).show();
                    } catch (JSONException e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        throw new RuntimeException(e);
                    }
                } else if (playerId.length() < 6) {
                    Toast.makeText(this, "Invalid player id <6", Toast.LENGTH_SHORT).show();
                } else if (playerId.length() >= 13) {
                    Toast.makeText(this, "Invalid player id >13", Toast.LENGTH_SHORT).show();
                } else if (itemId == null) {
                    Toast.makeText(this, "Please Select package", Toast.LENGTH_SHORT).show();
                } else if (transId.isEmpty()) {
                    Toast.makeText(this, "Enter transaction id", Toast.LENGTH_SHORT).show();
                } else if (transId.length() < 4) {
                    Toast.makeText(this, "Invalid transaction id <4", Toast.LENGTH_SHORT).show();
                } else if (binding.numberEd.getVisibility() == View.VISIBLE && number.isEmpty()) {
                    Toast.makeText(this, "Enter payment number", Toast.LENGTH_SHORT).show();
                } else if (SELECTED == 0) {
                    Toast.makeText(this, "Please select a payment method!", Toast.LENGTH_SHORT).show();
                } else {
                    //call api
                    sendDataIntoSever();
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void sendDataIntoSever() {
        try {
            progressDialogHelper.showProgressDialog(PurchaseActivity.this);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("product_id", pId);
            jsonObject.put("quantity", 1);
            jsonObject.put("items_id", itemId);
            jsonObject.put("name", "Dummy user");
            jsonObject.put("phone", "017XXXXXXXX");
            jsonObject.put("email", "john@example.com");
            jsonObject.put("customer_data", playerId);
            jsonObject.put("method_id", SELECTED);
            jsonObject.put("number", number);
            jsonObject.put("transaction_id", transId);
            jsonObject.put("uid", DEVICE_ID);
            jsonObject.put("token", FCM_TOKEN);

            String json = jsonObject.toString();

            requestHelper.post(ApiHelper.KEY_ADD_ORDER, json, new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    runOnUiThread(() -> {
                        progressDialogHelper.dismissProgressDialog();
                        Log.d("RESPONSE", "response: " + response);
                        try {
                            JSONObject jsonObject = new JSONObject(response);
                            if (jsonObject.getBoolean("status")) {
                                JSONObject orderObj = jsonObject.getJSONObject("order");
                                showOrderSuccessDialog(orderObj);
                            } else {
                                Toast.makeText(PurchaseActivity.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Toast.makeText(PurchaseActivity.this, "Parsing Error", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        progressDialogHelper.dismissProgressDialog();
                        binding.numberEd.setVisibility(VISIBLE);
                        binding.payNmberTv.setVisibility(VISIBLE);
                        Toast.makeText(PurchaseActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                        Log.e("RESPONSE", "error: " + error);
                    });
                }
            });

        } catch (JSONException e) {
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            binding.numberEd.setVisibility(VISIBLE);
            binding.payNmberTv.setVisibility(VISIBLE);
            Toast.makeText(this, "JSON Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            binding.numberEd.setVisibility(VISIBLE);
            binding.payNmberTv.setVisibility(VISIBLE);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showOrderSuccessDialog(JSONObject orderObj) {
        try {
            Dialog dialog = new Dialog(PurchaseActivity.this);
            Objects.requireNonNull(dialog.getWindow()).setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.setContentView(R.layout.dialog_order_success);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(dialog.getWindow().getAttributes());
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.CENTER;
            dialog.getWindow().setAttributes(lp);
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            ImageView productImg = dialog.findViewById(R.id.productImg);
            TextView productNameTv = dialog.findViewById(R.id.productNameTv);
            TextView playerIdTv = dialog.findViewById(R.id.playerIdTv);
            TextView transactionTv = dialog.findViewById(R.id.transactionTv);
            TextView numberTv = dialog.findViewById(R.id.numberTv);
            TextView emailTv = dialog.findViewById(R.id.emailTv);
            TextView cretedAtTv = dialog.findViewById(R.id.cretedAtTv);
            TextView orderIdTv = dialog.findViewById(R.id.orderIdTv);
            Button okBtn = dialog.findViewById(R.id.okBtn);

            // Set data
            Glide.with(this)
                    .load(PRODUCT_IMAGE.isEmpty() ? R.drawable.placeholder : PRODUCT_IMAGE)
                    .placeholder(R.drawable.placeholder)
                    .into(productImg);

            productNameTv.setText("Product: " + slug);
            playerIdTv.setText("Player ID: " + orderObj.getString("customer_data"));
            transactionTv.setText("Transaction ID: " + orderObj.getString("transaction_id"));
            numberTv.setText("Number: " + orderObj.getString("number"));
            cretedAtTv.setText("Date: " + orderObj.getString("created_at").substring(0, 10));
            emailTv.setText("Package: " + packageProduct);
            orderIdTv.setText("Order ID: "+String.valueOf(orderObj.getInt("id")));

            okBtn.setOnClickListener(v -> {
                dialog.dismiss();
                binding.playerIdEd.setText(null);
                binding.transEd.setText(null);
                if (binding.numberEd.getVisibility() == VISIBLE)
                    binding.numberEd.setText(null);
            });

            dialog.show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error parsing order data", Toast.LENGTH_SHORT).show();
        }
    }



    private void showMethod() {
        try {
            requestHelper.get(ApiHelper.KEY_GET_PAYMENT, new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    runOnUiThread(() -> {
                        parsePaymentJSON(response);
                        progressDialogHelper.dismissProgressDialog();
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        progressDialogHelper.dismissProgressDialog();
                        Toast.makeText(PurchaseActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            progressDialogHelper.dismissProgressDialog();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void parsePaymentJSON(String response) {
        try {
            Log.d("PAYMENT", "response: " + response);
            JSONObject jsonObject = new JSONObject(response);
            JSONArray dataArray = jsonObject.getJSONArray("data");

            List<PaymentMethod> paymentList = new ArrayList<>();

            for (int i = 0; i < dataArray.length(); i++) {
                JSONObject obj = dataArray.getJSONObject(i);
                paymentList.add(new PaymentMethod(
                        obj.getInt("id"),
                        obj.getString("icon"),
                        obj.getString("method"),
                        obj.getString("description"),
                        obj.getString("number"),
                        obj.getInt("status")
                ));
            }

            PaymentAdapter adapter = new PaymentAdapter(this, paymentList, this);
            binding.paymentRv.setLayoutManager(new GridLayoutManager(this, 3)); // 2 columns grid
            binding.paymentRv.setAdapter(adapter);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to load payments", Toast.LENGTH_SHORT).show();
            Log.e("PAYMENT", "error: " + e.getMessage());
        }
    }


    @Override
    public void onItemClicked(ProductItem item) {
        itemId = String.valueOf(item.getId());
        packageProduct = item.getName();
    }

    @Override
    public void onItemClicked(PaymentMethod model) {
        SELECTED = model.getId();
        binding.numberTv.setText(model.getMethod() + ": " + model.getNumber());
        binding.hideLayout.setVisibility(VISIBLE);
        METHOD = model.getMethod();
        NUMBER = model.getNumber();
    }
}