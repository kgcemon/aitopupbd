package com.gamebazar.topup.activity.purchase;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.gamebazar.topup.R;
import com.gamebazar.topup.adapters.item.ItemsAdapter;
import com.gamebazar.topup.databinding.ActivityPurchaseBinding;
import com.gamebazar.topup.db.PreferenceManager;
import com.gamebazar.topup.helper.insets.SystemBarsHelper;
import com.gamebazar.topup.helper.progress.ProgressDialogHelper;
import com.gamebazar.topup.listener.item.ItemListener;
import com.gamebazar.topup.models.item.ProductItem;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.common.Constants;
import com.gamebazar.topup.utilities.common.Links;
import com.gamebazar.topup.utilities.request.RequestHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Product screen — the website's /topup/[id]/[slug] page as a guest sees it:
 * hero, "1 Select Recharge", "2 Account Info", "3 Select one option" (Manual
 * Pay with bKash / Nagad / Rocket numbers), Rules & Conditions and Reviews.
 * Data comes from /api/app-product/{slug}; the order still goes to
 * /api/add-order exactly as app 1.0 sends it.
 */
public class PurchaseActivity extends AppCompatActivity implements ItemListener {

    /** Website PaymentNumberCard colours. */
    private static final class MethodStyle {
        final int solid, tint;

        MethodStyle(int solid, int tint) {
            this.solid = solid;
            this.tint = tint;
        }
    }

    private static MethodStyle styleOf(String key) {
        switch (key) {
            case "NAGAD":
                return new MethodStyle(0xFFF42534, 0xFFFDE7E8);
            case "ROCKET":
                return new MethodStyle(0xFF8C3494, 0xFFF1E5F3);
            default:
                return new MethodStyle(0xFFE2136E, 0xFFFCE7F1);
        }
    }

    private static final class Method {
        int id;
        String key, label, number, icon;
    }

    private ActivityPurchaseBinding binding;
    private ProgressDialogHelper progressDialogHelper;
    private RequestHelper requestHelper;

    private String slug, deviceId, fcmToken;
    private String productName = "", productImage = "", whatsappNumber = "";
    private int productId;
    private boolean stockOut, manualEnabled;
    private int bkashMinAmount;
    private String bkashMinMode = "OFF", bkashMinWarning = "";

    private final List<ProductItem> itemList = new ArrayList<>();
    private final List<Method> methods = new ArrayList<>();
    private ProductItem selectedItem;
    private String selectedMethodKey;
    private boolean wasBelowMin = false;

    // Player name check — website PlayerNameCheck: debounce, Free Fire uid pattern,
    // and a ticket so a slow reply for an older id is dropped.
    private static final long NAME_CHECK_DEBOUNCE_MS = 600;
    private static final java.util.regex.Pattern UID_PATTERN = java.util.regex.Pattern.compile("^\\d{6,15}$");
    private final Handler nameCheckHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingNameCheck;
    private int nameCheckTicket = 0;
    private boolean nameCheckEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SystemBarsHelper.enable(this);
        binding = ActivityPurchaseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarsHelper.applyInsets(binding.getRoot());

        binding.backImg.setOnClickListener(v -> finish());
        getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });

        progressDialogHelper = new ProgressDialogHelper();
        requestHelper = new RequestHelper();

        PreferenceManager prefs = new PreferenceManager(this);
        String logo = prefs.getString(Constants.KEY_LOGO_URL);
        Glide.with(this).load(logo != null && !logo.isEmpty() ? logo : ApiHelper.KEY_IMAGE_URL + "images/logo.png").into(binding.logoImg);

        slug = getIntent().getStringExtra(Constants.KEY_SLUG);
        deviceId = prefs.getString(Constants.KEY_DEVICE_ID);
        fcmToken = prefs.getString(Constants.KEY_FCM_TOKEN);

        if (slug == null || deviceId == null) {
            Toast.makeText(this, "Something is wrong!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.submitBtn.setOnClickListener(v -> submit());
        binding.numberRow.setOnClickListener(v -> copyNumber());
        loadData();
    }

    // ------------------------------------------------------------------ load
    private void loadData() {
        binding.loadingBar.setVisibility(VISIBLE);
        binding.content.setVisibility(GONE);
        requestHelper.get(ApiHelper.KEY_APP_PRODUCT + "/" + Uri.encode(slug), new RequestHelper.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                if (isFinishing()) return;
                try {
                    render(new JSONObject(response).getJSONObject("data"));
                    binding.loadingBar.setVisibility(GONE);
                    binding.content.setVisibility(VISIBLE);
                } catch (Exception e) {
                    e.printStackTrace();
                    failLoad();
                }
            }

            @Override
            public void onFailure(String error) {
                if (!isFinishing()) failLoad();
            }
        });
    }

    private void failLoad() {
        Toast.makeText(this, "প্রোডাক্টটি লোড করা যায়নি। আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void render(JSONObject d) throws JSONException {
        productId = d.getInt("id");
        productName = d.getString("name");
        productImage = d.optString("image", "");
        stockOut = d.optBoolean("stockOut", false);
        whatsappNumber = d.optString("whatsappNumber", "");

        // Hero
        Glide.with(this).load(productImage).placeholder(R.drawable.placeholder).into(binding.catImg);
        binding.slugTv.setText(productName);
        binding.serverTv.setText("⚡ " + d.optString("category", "") + " / Top up");

        // 1. Select Recharge
        JSONArray options = d.getJSONArray("options");
        itemList.clear();
        for (int i = 0; i < options.length(); i++) {
            JSONObject o = options.getJSONObject(i);
            itemList.add(new ProductItem(o.getInt("id"), o.getString("label"), o.getDouble("price"), "", o.optBoolean("outOfStock", false)));
        }
        binding.rechargeCard.setVisibility(itemList.isEmpty() ? GONE : VISIBLE);
        binding.priceRv.setLayoutManager(new GridLayoutManager(this, 2));
        binding.priceRv.setAdapter(new ItemsAdapter(this, itemList, this));

        // 2. Account Info
        String inputLabel = d.optString("inputLabel", "");
        if (inputLabel.isEmpty()) inputLabel = "এখানে প্লেয়ার আইডি কোড দিন";
        binding.nameTv.setText(inputLabel);
        binding.playerIdEd.setHint(inputLabel);
        setupNameCheck(d.optBoolean("nameCheckEnabled", false));

        // 3. Payment
        JSONObject pay = d.getJSONObject("payment");
        manualEnabled = pay.optBoolean("manualEnabled", false);
        bkashMinAmount = pay.optInt("bkashMinAmount", 0);
        bkashMinMode = pay.optString("bkashMinMode", "OFF");
        bkashMinWarning = pay.optString("bkashMinWarning", "");
        binding.payOptionTitle.setText(pay.optString("manualTitle", "Manual Pay"));
        Glide.with(this).load(pay.optString("manualIcon", "")).into(binding.payOptionIcon);
        methods.clear();
        JSONArray m = pay.optJSONArray("methods");
        if (m != null) {
            for (int i = 0; i < m.length(); i++) {
                JSONObject o = m.getJSONObject(i);
                Method method = new Method();
                method.id = o.getInt("id");
                method.key = o.getString("key");
                method.label = o.getString("label");
                method.number = o.getString("number");
                method.icon = o.optString("icon", "");
                methods.add(method);
            }
        }
        binding.stockOutTv.setVisibility(stockOut ? VISIBLE : GONE);

        renderRules(d.optJSONArray("rules"));
        renderReviews(d.optJSONObject("reviews"));
        refreshPayment();
    }

    // ------------------------------------------------------------ name check
    private void setupNameCheck(boolean enabled) {
        nameCheckEnabled = enabled;
        // Off in admin for this product → the strip is never shown.
        binding.nameCheckBox.setVisibility(enabled ? VISIBLE : GONE);
        if (!enabled) return;
        showNameIdle();
        binding.playerIdEd.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                onPlayerIdChanged(s.toString().trim());
            }
        });
    }

    private void onPlayerIdChanged(String uid) {
        if (!nameCheckEnabled) return;
        if (pendingNameCheck != null) nameCheckHandler.removeCallbacks(pendingNameCheck);

        if (!UID_PATTERN.matcher(uid).matches()) {
            nameCheckTicket++; // cancel any reply still in flight
            showNameIdle();
            return;
        }

        showNameLoading();
        pendingNameCheck = () -> {
            int ticket = ++nameCheckTicket;
            String url = ApiHelper.KEY_APP_NAME_CHECK + "?productId=" + productId + "&uid=" + Uri.encode(uid);
            requestHelper.get(url, new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    if (isFinishing() || ticket != nameCheckTicket) return;
                    try {
                        JSONObject r = new JSONObject(response);
                        if (r.optBoolean("ok", false)) showNameFound(r.optString("nickname", ""), r.optInt("level", -1));
                        else showNameError(r.optString("error", "নাম আনা গেল না, আবার চেষ্টা করুন"));
                    } catch (JSONException e) {
                        showNameError("নাম আনা গেল না, আবার চেষ্টা করুন");
                    }
                }

                @Override
                public void onFailure(String error) {
                    if (!isFinishing() && ticket == nameCheckTicket) showNameError("নাম আনা গেল না, আবার চেষ্টা করুন");
                }
            });
        };
        nameCheckHandler.postDelayed(pendingNameCheck, NAME_CHECK_DEBOUNCE_MS);
    }

    private void styleNameBox(int bg, int textColor, String text, boolean spinner, boolean tick) {
        binding.nameCheckBox.setBackgroundResource(bg);
        binding.nameCheckTv.setTextColor(textColor);
        binding.nameCheckTv.setText(text);
        binding.nameCheckSpinner.setVisibility(spinner ? VISIBLE : GONE);
        binding.nameCheckTick.setVisibility(tick ? VISIBLE : GONE);
        binding.nameCheckLevel.setVisibility(GONE);
    }

    private void showNameIdle() {
        styleNameBox(R.drawable.bg_namecheck_gray, 0xFF6B7280, "আপনার গেম আইডির নাম চেক করুন", false, false);
    }

    private void showNameLoading() {
        styleNameBox(R.drawable.bg_namecheck_gray, 0xFF6B7280, "নাম চেক করা হচ্ছে...", true, false);
    }

    private void showNameError(String message) {
        styleNameBox(R.drawable.bg_namecheck_red, 0xFFDC2626, message, false, false);
    }

    private void showNameFound(String nickname, int level) {
        styleNameBox(R.drawable.bg_namecheck_primary, Color.WHITE, nickname, false, true);
        if (level >= 0) {
            binding.nameCheckLevel.setText("· Lv " + level);
            binding.nameCheckLevel.setVisibility(VISIBLE);
        }
    }

    // --------------------------------------------------------------- payment
    private boolean belowMin() {
        double price = selectedItem != null ? selectedItem.price : 0;
        return bkashMinAmount > 0 && price > 0 && price < bkashMinAmount && !"OFF".equals(bkashMinMode);
    }

    /** bKash leads normally; under the admin's minimum it drops to the end (website rule). */
    private List<Method> orderedMethods() {
        List<Method> list = new ArrayList<>();
        Method bkash = null;
        for (Method x : methods) {
            if ("BKASH".equals(x.key)) bkash = x;
            else list.add(x);
        }
        if (bkash != null) {
            if (belowMin()) list.add(bkash);
            else list.add(0, bkash);
        }
        return list;
    }

    private Method selectedMethod() {
        for (Method x : methods) if (x.key.equals(selectedMethodKey)) return x;
        return null;
    }

    private void refreshPayment() {
        boolean anyMethod = manualEnabled && !methods.isEmpty();
        binding.noMethodTv.setVisibility(anyMethod ? GONE : VISIBLE);
        binding.payOption.setVisibility(anyMethod ? VISIBLE : GONE);

        boolean below = belowMin();
        List<Method> ordered = orderedMethods();
        if (anyMethod && (selectedMethodKey == null || below != wasBelowMin)) {
            selectedMethodKey = ordered.get(0).key; // whatever now sits first, like the website
        }
        wasBelowMin = below;

        if (!anyMethod) {
            binding.pickPackageBox.setVisibility(GONE);
            binding.hideLayout.setVisibility(GONE);
        } else if (selectedItem == null) {
            binding.pickPackageBox.setVisibility(VISIBLE);
            binding.hideLayout.setVisibility(GONE);
        } else {
            binding.pickPackageBox.setVisibility(GONE);
            binding.hideLayout.setVisibility(VISIBLE);
            renderMethodButtons(ordered);
            renderNumberCard(selectedMethod(), below);
        }

        double price = selectedItem != null ? selectedItem.price : 0;
        SpannableStringBuilder need = new SpannableStringBuilder("প্রোডাক্ট কিনতে আপনার প্রয়োজন ");
        int s = need.length();
        need.append(formatTaka(price));
        need.setSpan(new StyleSpan(Typeface.BOLD), s, need.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        need.append(" টাকা।");
        binding.needAmountTv.setText(need);

        Method sel = selectedMethod();
        boolean bkashBlocked = sel != null && "BKASH".equals(sel.key) && below;
        binding.submitBtn.setEnabled(anyMethod && selectedItem != null && !stockOut && !bkashBlocked);
    }

    private void renderMethodButtons(List<Method> ordered) {
        LinearLayout row = binding.methodRow;
        row.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (int i = 0; i < ordered.size(); i++) {
            Method m = ordered.get(i);
            View btn = inflater.inflate(R.layout.item_method_btn, row, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(dp(8));
            btn.setBackgroundResource(m.key.equals(selectedMethodKey) ? R.drawable.bg_method_btn_active : R.drawable.bg_method_btn);
            ((TextView) btn.findViewById(R.id.methodLabel)).setText(m.key);
            Glide.with(this).load(m.icon).transform(new CircleCrop()).into((ImageView) btn.findViewById(R.id.methodIcon));
            btn.setOnClickListener(v -> {
                selectedMethodKey = m.key;
                refreshPayment();
            });
            row.addView(btn, lp);
        }
    }

    private void renderNumberCard(Method m, boolean below) {
        if (m == null) return;
        MethodStyle st = styleOf(m.key);
        boolean warning = "BKASH".equals(m.key) && below;

        GradientDrawable card = new GradientDrawable();
        card.setColor(Color.WHITE);
        card.setCornerRadius(dp(12));
        card.setStroke(dp(1), warning ? 0xFFFCD34D : st.solid);
        binding.numberCard.setBackground(card);
        binding.numberCard.setClipToOutline(true);
        binding.numberCard.setPadding(dp(1), dp(1), dp(1), dp(1)); // keep the coloured border visible around the tinted header

        GradientDrawable header = new GradientDrawable();
        float r = dp(12);
        header.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        header.setColor(warning ? 0xFFFFFBEB : st.tint);
        binding.numberCardHeader.setBackground(header);

        Glide.with(this).load(m.icon).transform(new CircleCrop()).into(binding.numberCardIcon);
        binding.numberCardTitle.setTextColor(st.solid);
        binding.numberCardTitle.setText(warning ? m.label : m.label + " Personal নাম্বারে Send Money করুন");

        binding.numberRow.setVisibility(warning ? GONE : VISIBLE);
        binding.warningRow.setVisibility(warning ? VISIBLE : GONE);
        binding.sendMoneyHint.setVisibility(warning ? GONE : VISIBLE);
        binding.warningTv.setText(bkashMinWarning);
        binding.numberTv.setText(m.number);
        setCopyState(false, st.solid);
    }

    private void setCopyState(boolean copied, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(6));
        bg.setColor(copied ? 0xFF16A34A : color);
        binding.copyBtn.setBackground(bg);
        binding.copyLabel.setText(copied ? "কপি হয়েছে" : "কপি করুন");
        binding.copyIcon.setImageResource(copied ? R.drawable.ic_check_white : R.drawable.ic_copy);
    }

    private void copyNumber() {
        Method m = selectedMethod();
        if (m == null) return;
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("number", m.number));
        int color = styleOf(m.key).solid;
        setCopyState(true, color);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing() && m.key.equals(selectedMethodKey)) setCopyState(false, color);
        }, 1500);
    }

    @Override
    public void onItemClicked(ProductItem item) {
        selectedItem = item;
        refreshPayment();
    }

    // ----------------------------------------------------------------- rules
    private void renderRules(JSONArray rules) {
        if (rules == null || rules.length() == 0) {
            binding.rulesCard.setVisibility(GONE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rules.length(); i++) {
            if (i > 0) sb.append("\n");
            sb.append("•  ").append(rules.optString(i));
        }
        binding.rulesTv.setText(sb);
        binding.rulesCard.setVisibility(VISIBLE);
    }

    // --------------------------------------------------------------- reviews
    private void renderReviews(JSONObject reviews) throws JSONException {
        if (reviews == null || reviews.optInt("count", 0) == 0) {
            binding.reviewsCard.setVisibility(GONE);
            return;
        }
        double avg = reviews.optDouble("average", 0);
        binding.reviewAvg.setText(String.format(Locale.US, "%.1f", avg));
        fillStars(binding.reviewAvgStars, (int) Math.round(avg), 14);
        binding.reviewCount.setText("(" + reviews.optInt("count") + " রিভিউ)");

        LinearLayout list = binding.reviewsList;
        list.removeAllViews();
        JSONArray items = reviews.optJSONArray("items");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject r = items.getJSONObject(i);
                View v = getLayoutInflater().inflate(R.layout.item_review, list, false);
                String name = r.optString("name", "User");
                ((TextView) v.findViewById(R.id.reviewName)).setText(name);
                ((TextView) v.findViewById(R.id.reviewDate)).setText(r.optString("date", ""));
                ((TextView) v.findViewById(R.id.reviewComment)).setText(r.optString("comment", ""));
                ((TextView) v.findViewById(R.id.reviewInitial)).setText(name.isEmpty() ? "U" : name.substring(0, 1).toUpperCase(Locale.ROOT));
                String photo = r.optString("photo", "");
                if (!photo.isEmpty()) {
                    ImageView iv = v.findViewById(R.id.reviewPhoto);
                    iv.setVisibility(VISIBLE);
                    Glide.with(this).load(photo).transform(new CircleCrop()).into(iv);
                }
                fillStars(v.findViewById(R.id.reviewStars), r.optInt("rating", 0), 14);
                list.addView(v);
            }
        }
        binding.reviewsCard.setVisibility(VISIBLE);
    }

    private void fillStars(LinearLayout row, int rating, int sizeDp) {
        row.removeAllViews();
        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(this);
            star.setImageResource(i <= rating ? R.drawable.ic_star : R.drawable.ic_star_empty);
            row.addView(star, new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        }
    }

    // ---------------------------------------------------------------- submit
    private void submit() {
        String playerId = binding.playerIdEd.getText() != null ? binding.playerIdEd.getText().toString().trim() : "";
        String trx = binding.transEd.getText() != null ? binding.transEd.getText().toString().trim() : "";
        Method method = selectedMethod();

        if (selectedItem == null) {
            Toast.makeText(this, "প্যাকেজ সিলেক্ট করুন।", Toast.LENGTH_SHORT).show();
            return;
        }
        if (playerId.isEmpty()) {
            binding.playerIdEd.requestFocus();
            Toast.makeText(this, binding.nameTv.getText(), Toast.LENGTH_SHORT).show();
            return;
        }
        if (method == null) {
            Toast.makeText(this, "পেমেন্ট মেথড সিলেক্ট করুন।", Toast.LENGTH_SHORT).show();
            return;
        }
        if (trx.isEmpty()) {
            binding.transEd.requestFocus();
            Toast.makeText(this, "ট্রানজেকশন আইডি দিন।", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject body = new JSONObject();
            body.put("product_id", String.valueOf(productId));
            body.put("quantity", 1);
            body.put("items_id", String.valueOf(selectedItem.id));
            body.put("customer_data", playerId);
            body.put("method_id", method.id);
            body.put("number", "");
            body.put("transaction_id", trx);
            body.put("uid", deviceId);
            body.put("token", fcmToken != null ? fcmToken : "");

            binding.submitBtn.setEnabled(false);
            binding.submitBtn.setText("প্রসেসিং...");
            ProductItem orderedItem = selectedItem;
            String methodLabel = method.key;
            requestHelper.post(ApiHelper.KEY_ADD_ORDER, body.toString(), new RequestHelper.ApiCallback() {
                @Override
                public void onSuccess(String response) {
                    resetSubmit();
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.optBoolean("status", false)) {
                            showSuccess(json.getJSONObject("order"), orderedItem, methodLabel);
                        } else {
                            Toast.makeText(PurchaseActivity.this, json.optString("message", "অর্ডার করা যায়নি"), Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        Toast.makeText(PurchaseActivity.this, "Parsing Error", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(String error) {
                    resetSubmit();
                    Toast.makeText(PurchaseActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                }
            });
        } catch (JSONException e) {
            resetSubmit();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void resetSubmit() {
        binding.submitBtn.setText("অর্ডার করুন");
        refreshPayment();
    }

    private void showSuccess(JSONObject order, ProductItem item, String methodLabel) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_order_success);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(dialog.getWindow().getAttributes());
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.CENTER;
            dialog.getWindow().setAttributes(lp);
        }
        dialog.setCancelable(false);

        String orderNo = "#" + order.optInt("id");
        ((TextView) dialog.findViewById(R.id.orderIdTv)).setText(orderNo);
        LinearLayout rows = dialog.findViewById(R.id.detailRows);
        addDetail(rows, "প্রোডাক্ট", productName + " — " + item.name, false);
        addDetail(rows, "প্লেয়ার আইডি", order.optString("customer_data"), false);
        addDetail(rows, "পরিমাণ", formatTaka(item.price) + " টাকা", false);
        addDetail(rows, "পেমেন্ট মেথড", methodLabel, false);
        addDetail(rows, "ট্রানজেকশন আইডি", order.optString("transaction_id"), true);
        String created = order.optString("created_at", "");
        addDetail(rows, "সময়", created.length() >= 16 ? created.substring(0, 16) : created, false);
        addDetail(rows, "স্ট্যাটাস", "Pending", false);

        dialog.findViewById(R.id.helpBtn).setOnClickListener(v -> {
            String msg = "আসসালামু আলাইকুম, আমার অর্ডার " + orderNo + " (" + productName + " — " + item.name
                    + ", মূল্য " + formatTaka(item.price) + " টাকা) নিয়ে সাহায্য দরকার।";
            Links.openBrowser(this, "https://wa.me/88" + whatsappNumber + "?text=" + Uri.encode(msg));
        });
        dialog.findViewById(R.id.okBtn).setOnClickListener(v -> {
            dialog.dismiss();
            binding.playerIdEd.setText(null);
            binding.transEd.setText(null);
        });
        dialog.show();
    }

    private void addDetail(LinearLayout parent, String label, String value, boolean mono) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(0xFF6B7280);
        l.setTypeface(font(R.font.hind_siliguri));
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setGravity(Gravity.END);
        v.setTextColor(0xFF1F2937);
        if ("Pending".equals(value) && "স্ট্যাটাস".equals(label)) {
            v.setBackgroundResource(R.drawable.bg_status_hold);
            v.setTextColor(0xFF92400E);
            v.setPadding(dp(10), dp(2), dp(10), dp(2));
            v.setTextSize(12);
            v.setTypeface(font(R.font.hind_siliguri_bold));
        } else if (mono) {
            v.setTextSize(12);
            v.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        } else {
            v.setTextSize(14);
            v.setTypeface(font(R.font.hind_siliguri_semibold));
        }
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.setMarginStart(dp(12));
        row.addView(v, vp);
        parent.addView(row);
    }

    // --------------------------------------------------------------- helpers
    private static String formatTaka(double amount) {
        return amount == Math.floor(amount) ? String.valueOf((long) amount) : String.format(Locale.US, "%.2f", amount);
    }

    private Typeface font(int res) {
        try {
            Typeface t = androidx.core.content.res.ResourcesCompat.getFont(this, res);
            return t != null ? t : Typeface.DEFAULT;
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
