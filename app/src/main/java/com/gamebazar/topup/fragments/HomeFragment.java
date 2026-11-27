package com.gamebazar.topup.fragments;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.denzcoskun.imageslider.constants.ScaleTypes;
import com.denzcoskun.imageslider.interfaces.ItemClickListener;
import com.denzcoskun.imageslider.models.SlideModel;
import com.gamebazar.topup.R;
import com.gamebazar.topup.activity.home.MainActivity;
import com.gamebazar.topup.databinding.FragmentHomeBinding;
import com.gamebazar.topup.db.PreferenceManager;
import com.gamebazar.topup.utilities.api.ApiHelper;
import com.gamebazar.topup.utilities.common.Constants;
import com.gamebazar.topup.utilities.common.Links;
import com.gamebazar.topup.utilities.request.RequestHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Home tab — the website's signed-out home page: notice bar, banner slider,
 * social buttons, product sections, recent-orders feed and footer, all from
 * /api/app-home so it follows whatever the admin panel shows on the site.
 */
public class HomeFragment extends Fragment {

    private static final int[] TONE_BG = {
            R.drawable.bg_tone_emerald, R.drawable.bg_tone_sky, R.drawable.bg_tone_amber,
            R.drawable.bg_tone_rose, R.drawable.bg_tone_violet, R.drawable.bg_tone_slate};
    private static final int[] TONE_FG = {
            0xFF10A846, 0xFF1683D8, 0xFFF26C0C, 0xFFE7377D, 0xFF7048DC, 0xFF3F4C61};

    private FragmentHomeBinding binding;
    private RequestHelper apiHelper;
    private boolean noticeDismissed = false;
    private final List<ValueAnimator> animators = new ArrayList<>();

    public HomeFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        apiHelper = new RequestHelper();

        binding.refreshBtn.setOnClickListener(v -> loadHome(false));
        binding.noticeClose.setOnClickListener(v -> {
            noticeDismissed = true;
            binding.noticeBar.setVisibility(GONE);
        });
        binding.recentOrders.ordersRefresh.setOnClickListener(v -> {
            ObjectAnimator spin = ObjectAnimator.ofFloat(binding.recentOrders.ordersRefreshIcon, View.ROTATION, 0f, 360f);
            spin.setDuration(850);
            spin.start();
            loadHome(true);
        });

        startPulse(binding.noticePing, 1.6f);
        startPulse(binding.recentOrders.liveHalo, 1.9f);

        loadHome(false);
        return binding.getRoot();
    }

    private void startPulse(View v, float scale) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.7f, scale),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.7f, scale),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.8f, 0f));
        a.setDuration(1600);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.start();
        animators.add(a);
    }

    private void loadHome(boolean quiet) {
        if (!quiet) {
            binding.noDataLi.setVisibility(VISIBLE);
            binding.loadingBar.setVisibility(VISIBLE);
            binding.refreshBtn.setVisibility(GONE);
            binding.noDataTv.setText("Please Wait");
        }
        apiHelper.get(ApiHelper.KEY_APP_HOME, new RequestHelper.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                if (!isAdded() || binding == null) return;
                try {
                    render(new JSONObject(response));
                    binding.noDataLi.setVisibility(GONE);
                } catch (Exception e) {
                    e.printStackTrace();
                    showError(quiet);
                }
            }

            @Override
            public void onFailure(String error) {
                if (!isAdded() || binding == null) return;
                showError(quiet);
            }
        });
    }

    private void showError(boolean quiet) {
        if (quiet) return; // a failed feed refresh keeps what is already on screen
        binding.noDataLi.setVisibility(VISIBLE);
        binding.loadingBar.setVisibility(GONE);
        binding.noDataTv.setText("ইন্টারনেট সংযোগ চেক করে আবার চেষ্টা করুন");
        binding.refreshBtn.setVisibility(VISIBLE);
    }

    private void render(JSONObject root) throws Exception {
        JSONObject site = root.getJSONObject("site");
        String logo = site.optString("logo", "");
        String whatsapp = site.optString("whatsappNumber", "");

        PreferenceManager prefs = new PreferenceManager(requireContext());
        prefs.putString(Constants.KEY_LOGO_URL, logo);
        prefs.putString(Constants.KEY_WHATSAPP, whatsapp);
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).setLogo(logo);

        renderNotice(root.optString("notice", ""));
        renderBanners(root.optJSONArray("banners"));
        renderSocial(site);
        renderSections(root.optJSONArray("sections"));
        renderRecentOrders(root.optJSONArray("recentOrders"));
        renderFooter(site);
    }

    // ---------------------------------------------------------------- notice
    private void renderNotice(String message) {
        if (message.isEmpty() || noticeDismissed) {
            binding.noticeBar.setVisibility(GONE);
            return;
        }
        binding.noticeTv.setText(message);
        binding.noticeTv.setSelected(true); // starts the marquee when the text is wider than the bar
        binding.noticeBar.setVisibility(VISIBLE);
    }

    // --------------------------------------------------------------- banners
    private void renderBanners(JSONArray banners) throws Exception {
        if (banners == null || banners.length() == 0) {
            binding.sliderCard.setVisibility(GONE);
            return;
        }
        List<SlideModel> slides = new ArrayList<>();
        List<String> links = new ArrayList<>();
        for (int i = 0; i < banners.length(); i++) {
            JSONObject b = banners.getJSONObject(i);
            slides.add(new SlideModel(b.getString("image"), null));
            links.add(b.optString("link", ""));
        }
        binding.imageSlider.setImageList(slides, ScaleTypes.CENTER_CROP);
        binding.imageSlider.setItemClickListener(new ItemClickListener() {
            @Override
            public void onItemSelected(int i) {
                if (i >= 0 && i < links.size()) Links.open(requireContext(), links.get(i));
            }

            @Override
            public void doubleClick(int i) {
            }
        });
        // 21:9 banner, like the website's aspect-[21/9] (screen width minus the 8dp gutters).
        ViewGroup.LayoutParams lp = binding.sliderCard.getLayoutParams();
        lp.height = (getResources().getDisplayMetrics().widthPixels - dp(16)) * 9 / 21;
        binding.sliderCard.setLayoutParams(lp);
        binding.sliderCard.setVisibility(VISIBLE);
    }

    // ---------------------------------------------------------------- social
    private void renderSocial(JSONObject site) {
        LinearLayout row = binding.socialRow;
        row.removeAllViews();
        String telegram = site.optString("telegramLink", "");
        String facebook = site.optString("facebookLink", "");
        String whatsapp = site.optString("whatsappNumber", "");

        List<View> buttons = new ArrayList<>();
        if (!telegram.isEmpty()) buttons.add(socialButton(R.drawable.ic_telegram, "Group", "Join Group", v -> Links.openBrowser(requireContext(), telegram)));
        if (!facebook.isEmpty()) buttons.add(socialButton(R.drawable.ic_facebook, "Page", "Facebook", v -> Links.openBrowser(requireContext(), facebook)));
        if (!whatsapp.isEmpty()) buttons.add(socialButton(R.drawable.ic_whatsapp, "Support", "Whatsapp", v -> Links.openWhatsapp(requireContext(), whatsapp)));

        if (buttons.isEmpty()) {
            row.setVisibility(GONE);
            return;
        }
        // Website grid is always three columns, so one or two buttons keep their width.
        int gap = dp(8);
        for (int i = 0; i < 3; i++) {
            View cell = i < buttons.size() ? buttons.get(i) : new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(gap);
            row.addView(cell, lp);
        }
        row.setVisibility(VISIBLE);
    }

    private View socialButton(int icon, String label, String name, View.OnClickListener click) {
        View v = getLayoutInflater().inflate(R.layout.item_social, binding.socialRow, false);
        ((ImageView) v.findViewById(R.id.socialIcon)).setImageResource(icon);
        ((TextView) v.findViewById(R.id.socialLabel)).setText(label);
        ((TextView) v.findViewById(R.id.socialName)).setText(name);
        v.setOnClickListener(click);
        return v;
    }

    // -------------------------------------------------------------- sections
    private void renderSections(JSONArray sections) throws Exception {
        LinearLayout container = binding.sectionsContainer;
        container.removeAllViews();
        if (sections == null) return;
        LayoutInflater inflater = getLayoutInflater();

        for (int s = 0; s < sections.length(); s++) {
            JSONObject section = sections.getJSONObject(s);
            View sectionView = inflater.inflate(R.layout.item_section, container, false);
            ((TextView) sectionView.findViewById(R.id.sectionTitle)).setText(section.getString("name"));
            LinearLayout grid = sectionView.findViewById(R.id.productsGrid);

            JSONArray products = section.getJSONArray("products");
            LinearLayout row = null;
            for (int p = 0; p < products.length(); p++) {
                if (p % 3 == 0) {
                    row = new LinearLayout(requireContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                row.addView(productTile(products.getJSONObject(p), row), tileParams(p % 3));
            }
            // Pad the last row so tiles keep the three-column width.
            if (row != null) {
                for (int k = row.getChildCount(); k < 3; k++) {
                    row.addView(new View(requireContext()), tileParams(k));
                }
            }
            container.addView(sectionView);
        }
    }

    private LinearLayout.LayoutParams tileParams(int column) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (column > 0) lp.setMarginStart(dp(16));
        return lp;
    }

    private View productTile(JSONObject p, ViewGroup parent) throws Exception {
        View tile = getLayoutInflater().inflate(R.layout.item_product, parent, false);
        ImageView image = tile.findViewById(R.id.itemImageIv);
        TextView name = tile.findViewById(R.id.itemNameTv);
        name.setText(p.getString("name"));
        Glide.with(this).load(p.getString("image")).placeholder(R.drawable.placeholder).into(image);

        boolean stockOut = p.optBoolean("stockOut", false);
        if (stockOut) {
            // opacity-60 grayscale, "Stock Out" pill, not tappable — as on the website.
            ColorMatrix gray = new ColorMatrix();
            gray.setSaturation(0f);
            image.setColorFilter(new ColorMatrixColorFilter(gray));
            image.setAlpha(0.6f);
            tile.findViewById(R.id.stockOutTv).setVisibility(VISIBLE);
            name.setTextColor(0xFF9CA3AF);
            tile.setClickable(false);
            tile.setBackground(null);
            return tile;
        }

        boolean external = p.optBoolean("external", false);
        String externalUrl = p.optString("externalUrl", "");
        String slug = p.getString("slug");
        tile.setOnClickListener(v -> {
            if (external) Links.openBrowser(requireContext(), externalUrl);
            else Links.openProduct(requireContext(), slug);
        });
        return tile;
    }

    // --------------------------------------------------------- recent orders
    private void renderRecentOrders(JSONArray orders) throws Exception {
        View card = binding.recentOrders.getRoot();
        LinearLayout list = binding.recentOrders.ordersList;
        list.removeAllViews();
        if (orders == null || orders.length() == 0) {
            card.setVisibility(GONE);
            return;
        }
        LayoutInflater inflater = getLayoutInflater();
        for (int i = 0; i < orders.length(); i++) {
            JSONObject o = orders.getJSONObject(i);
            View row = inflater.inflate(R.layout.item_recent_order, list, false);
            row.findViewById(R.id.rowDivider).setVisibility(i == 0 ? GONE : VISIBLE);

            int tone = i % TONE_BG.length;
            row.findViewById(R.id.avatar).setBackgroundResource(TONE_BG[tone]);
            ((ImageView) row.findViewById(R.id.avatarIcon)).setImageTintList(ColorStateList.valueOf(TONE_FG[tone]));
            String photo = o.optString("photo", "");
            if (!photo.isEmpty()) {
                ImageView iv = row.findViewById(R.id.avatarPhoto);
                iv.setVisibility(VISIBLE);
                Glide.with(this).load(photo).transform(new CircleCrop()).into(iv);
            }

            ((TextView) row.findViewById(R.id.orderName)).setText(o.optString("name", "Guest"));
            ((TextView) row.findViewById(R.id.orderSub)).setText(
                    o.optString("label", "") + " - ৳" + formatTaka(o.optDouble("amount", 0)));

            LinearLayout pill = row.findViewById(R.id.statusPill);
            TextView icon = row.findViewById(R.id.statusIcon);
            TextView label = row.findViewById(R.id.statusLabel);
            switch (o.optString("status", "PENDING")) {
                case "DONE":
                    pill.setBackgroundResource(R.drawable.bg_pill_done);
                    icon.setBackgroundResource(R.drawable.bg_pill_icon_done);
                    icon.setText("✓");
                    label.setText("Done");
                    label.setTextColor(0xFF10A846);
                    break;
                case "PROCESSING":
                    pill.setBackgroundResource(R.drawable.bg_pill_progress);
                    icon.setBackgroundResource(R.drawable.bg_pill_icon_progress);
                    icon.setText("↻");
                    label.setText("Processing");
                    label.setTextColor(0xFFE46F14);
                    break;
                default:
                    pill.setBackgroundResource(R.drawable.bg_pill_pending);
                    icon.setBackgroundResource(R.drawable.bg_pill_icon_pending);
                    icon.setText("•");
                    label.setText("Pending");
                    label.setTextColor(0xFF2563EB);
            }

            row.setAlpha(0f);
            row.setTranslationY(dp(14));
            row.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(i, 8) * 45L).setDuration(440).start();
            list.addView(row);
        }
        card.setVisibility(VISIBLE);
    }

    // ---------------------------------------------------------------- footer
    private void renderFooter(JSONObject site) {
        View footer = binding.footer.getRoot();
        String siteName = site.optString("name", "GamezoBD.com");
        String whatsapp = site.optString("whatsappNumber", "");
        String telegram = site.optString("telegramLink", "");
        String facebook = site.optString("facebookLink", "");
        String email = site.optString("contactEmail", "");

        Glide.with(this).load(site.optString("logo", "")).into(binding.footer.footerLogo);
        binding.footer.footerTagline.setText(site.optString("tagline", ""));

        SpannableStringBuilder wa = new SpannableStringBuilder("যেকোনো প্রয়োজনে আমাদের এই হোয়াটসঅ্যাপে যোগাযোগ করবেন। ");
        int start = wa.length();
        wa.append(whatsapp);
        wa.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), start, wa.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        wa.setSpan(new ForegroundColorSpan(Color.WHITE), start, wa.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.footer.footerWhatsappLine.setText(wa);
        binding.footer.footerWhatsappLine.setOnClickListener(v -> Links.openWhatsapp(requireContext(), whatsapp));

        binding.footer.footerWhatsappCard.setOnClickListener(v -> Links.openWhatsapp(requireContext(), whatsapp));
        binding.footer.footerTelegramCard.setOnClickListener(v -> Links.openBrowser(requireContext(), telegram));
        binding.footer.footerTelegramCard.setVisibility(telegram.isEmpty() ? GONE : VISIBLE);
        binding.footer.footerFacebookCard.setVisibility(facebook.isEmpty() ? GONE : VISIBLE);
        binding.footer.footerFacebookCard.setOnClickListener(v -> Links.openBrowser(requireContext(), facebook));

        binding.footer.footerHome.setOnClickListener(v -> binding.scroll.smoothScrollTo(0, 0));
        binding.footer.footerTopup.setOnClickListener(v -> binding.scroll.smoothScrollTo(0, binding.sectionsContainer.getTop()));
        binding.footer.footerBlog.setOnClickListener(v -> Links.openBrowser(requireContext(), Links.SITE + "/blog"));
        binding.footer.footerContact.setOnClickListener(v -> Links.openBrowser(requireContext(), Links.SITE + "/contact-us"));
        binding.footer.footerEmail.setText(email);
        binding.footer.footerEmail.setOnClickListener(v -> Links.openBrowser(requireContext(), "mailto:" + email));

        String[][] legal = {
                {"About Us", "/about-us"},
                {"Terms & Conditions", "/terms-and-conditions"},
                {"Privacy Policy", "/privacy-policy"},
                {"Refund & Return Policy", "/refund-policy"}};
        SpannableStringBuilder legalText = new SpannableStringBuilder();
        for (int i = 0; i < legal.length; i++) {
            if (i > 0) legalText.append("     ");
            int s = legalText.length();
            legalText.append(legal[i][0]);
            String url = Links.SITE + legal[i][1];
            legalText.setSpan(plainLink(url, 0xD1B1B1B1), s, legalText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.footer.footerLegal.setText(legalText);
        binding.footer.footerLegal.setMovementMethod(LinkMovementMethod.getInstance());

        binding.footer.footerDisclaimer.setText("Disclaimer: " + siteName + " is an independent top-up reseller and is not affiliated with, "
                + "endorsed by, or sponsored by Garena, Sea Group, Shopee or any game publisher. All game names, logos and "
                + "trademarks are the property of their respective owners and are used only to describe the products we resell.");

        SpannableStringBuilder copy = new SpannableStringBuilder("© " + siteName + " " + Calendar.getInstance().get(Calendar.YEAR)
                + " | All Rights Reserved | Developed By ");
        int s = copy.length();
        copy.append("Emon Khan");
        copy.setSpan(plainLink("https://wa.me/8801300300999", Color.WHITE), s, copy.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        copy.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), s, copy.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.footer.footerCopyright.setText(copy);
        binding.footer.footerCopyright.setMovementMethod(LinkMovementMethod.getInstance());

        footer.setVisibility(VISIBLE);
    }

    private ClickableSpan plainLink(String url, int color) {
        return new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                Links.openBrowser(widget.getContext(), url);
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(color);
                ds.setUnderlineText(false);
            }
        };
    }

    // --------------------------------------------------------------- helpers
    static String formatTaka(double amount) {
        return amount == Math.floor(amount) ? String.valueOf((long) amount) : String.format(java.util.Locale.US, "%.2f", amount);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        for (ValueAnimator a : animators) a.cancel();
        animators.clear();
        binding = null;
        super.onDestroyView();
    }
}
