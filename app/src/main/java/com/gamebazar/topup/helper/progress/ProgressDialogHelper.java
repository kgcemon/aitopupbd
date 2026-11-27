package com.gamebazar.topup.helper.progress;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ProgressDialogHelper {

    private AlertDialog progressDialog;

    public void showProgressDialog(Context context) {
        // Convert dp to pixels
        int frameSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 70, context.getResources().getDisplayMetrics()
        );

        int progressBarSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 50, context.getResources().getDisplayMetrics()
        );

        int paddingPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 10, context.getResources().getDisplayMetrics()
        );


        // Create FrameLayout with fixed size 60dp x 60dp
        FrameLayout frameLayout = new FrameLayout(context);
        FrameLayout.LayoutParams frameParams = new FrameLayout.LayoutParams(
                frameSizePx,
                frameSizePx
        );
        frameLayout.setLayoutParams(frameParams);

        // Set padding 10dp
        frameLayout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        // Rounded white background
        GradientDrawable bgDrawable = new GradientDrawable();
        bgDrawable.setColor(Color.parseColor("#FFFFFFFF"));
        bgDrawable.setCornerRadius(frameSizePx / 6f); // Rounded corners (~10dp)
        frameLayout.setBackground(bgDrawable);


        // Create ProgressBar with fixed size 50dp x 50dp
        ProgressBar progressBar = new ProgressBar(context);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                progressBarSizePx,
                progressBarSizePx,
                Gravity.CENTER
        );
        progressBar.setLayoutParams(progressParams);

        // Set ProgressBar tint color (#4e7e95)
        progressBar.getIndeterminateDrawable().setTint(Color.parseColor("#1D63E0"));

        // Add ProgressBar to FrameLayout
        frameLayout.addView(progressBar);

        // Build Material Dialog with the FrameLayout as its content
        progressDialog = new MaterialAlertDialogBuilder(context)
                .setView(frameLayout)
                .setCancelable(false)
                .create();

        progressDialog.show();

        // Set dialog window size and transparent background
        if (progressDialog.getWindow() != null) {
            progressDialog.getWindow().setLayout(frameSizePx, frameSizePx);
            progressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    public void dismissProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
}
