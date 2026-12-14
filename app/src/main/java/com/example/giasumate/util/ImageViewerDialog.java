package com.example.giasumate.util;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageViewerDialog {

    private static final float MAX_SCALE = 5f;

    private ImageViewerDialog() {
    }

    @SuppressLint("ClickableViewAccessibility")
    public static void show(Context context, String path) {
        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Color.BLACK);
        ImageView imageView = new ImageView(context);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setContentDescription("Ảnh phóng to");
        root.addView(imageView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dialog.setContentView(root);

        float[] scale = {1f};
        float[] last = {0f, 0f};
        ScaleGestureDetector scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        scale[0] = Math.max(1f, Math.min(MAX_SCALE, scale[0] * detector.getScaleFactor()));
                        imageView.setScaleX(scale[0]);
                        imageView.setScaleY(scale[0]);
                        if (scale[0] == 1f) {
                            imageView.setTranslationX(0f);
                            imageView.setTranslationY(0f);
                        }
                        return true;
                    }
                });
        GestureDetector tapDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                dialog.dismiss();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                scale[0] = scale[0] > 1f ? 1f : 2.5f;
                imageView.animate().scaleX(scale[0]).scaleY(scale[0]).translationX(0f).translationY(0f).setDuration(180).start();
                return true;
            }
        });

        root.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);
            tapDetector.onTouchEvent(event);
            if (event.getPointerCount() == 1 && scale[0] > 1f) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    last[0] = event.getX();
                    last[1] = event.getY();
                } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE && !scaleDetector.isInProgress()) {
                    imageView.setTranslationX(imageView.getTranslationX() + event.getX() - last[0]);
                    imageView.setTranslationY(imageView.getTranslationY() + event.getY() - last[1]);
                    last[0] = event.getX();
                    last[1] = event.getY();
                }
            }
            return true;
        });

        Handler main = new Handler(Looper.getMainLooper());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            Bitmap bitmap = ImageStorage.decodeSampled(path, 2048);
            main.post(() -> {
                if (bitmap == null) {
                    Toast.makeText(context, "Không mở được ảnh.", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                } else {
                    imageView.setImageBitmap(bitmap);
                }
            });
        });
        executor.shutdown();
        dialog.show();
    }
}
