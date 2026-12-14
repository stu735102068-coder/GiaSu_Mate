package com.example.giasumate.util;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ThumbnailLoader {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private ThumbnailLoader() {
    }

    public static void load(ImageView target, String path, int maxSize, int placeholderRes) {
        String key = path + "#" + maxSize;
        target.setTag(key);
        if (path == null) {
            showPlaceholder(target, placeholderRes);
            return;
        }
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            showBitmap(target, cached);
            return;
        }
        showPlaceholder(target, placeholderRes);
        EXECUTOR.execute(() -> {
            Bitmap bitmap = ImageStorage.decodeSampled(path, maxSize);
            if (bitmap != null) CACHE.put(key, bitmap);
            MAIN.post(() -> {
                if (key.equals(target.getTag()) && bitmap != null) {
                    showBitmap(target, bitmap);
                }
            });
        });
    }

    private static void showPlaceholder(ImageView target, int placeholderRes) {
        target.setScaleType(ImageView.ScaleType.CENTER);
        target.setImageResource(placeholderRes);
    }

    private static void showBitmap(ImageView target, Bitmap bitmap) {
        target.setScaleType(ImageView.ScaleType.CENTER_CROP);
        target.setImageBitmap(bitmap);
    }

    public static void evict(String path) {
        if (path == null) return;
        for (String key : CACHE.snapshot().keySet()) {
            if (key.startsWith(path + "#")) CACHE.remove(key);
        }
    }
}
