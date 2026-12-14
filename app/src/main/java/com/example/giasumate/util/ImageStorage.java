package com.example.giasumate.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class ImageStorage {

    private static final String PHOTO_DIR = "homework_photos";

    private ImageStorage() {
    }

    public static File getPhotoDir(Context context) {
        File dir = new File(context.getFilesDir(), PHOTO_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File createPhotoFile(Context context, int homeworkId) {
        String name = "hw_" + homeworkId + "_" + System.currentTimeMillis() + ".jpg";
        return new File(getPhotoDir(context), name);
    }

    public static Uri getUriForFile(Context context, File file) {
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
    }

    public static File copyFromUri(Context context, Uri source, int homeworkId) throws IOException {
        File target = createPhotoFile(context, homeworkId);
        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IOException("Không đọc được ảnh đã chọn");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        } catch (IOException e) {
            target.delete();
            throw e;
        }
        if (target.length() == 0) {
            target.delete();
            throw new IOException("Ảnh đã chọn rỗng");
        }
        return target;
    }

    public static Bitmap decodeSampled(String path, int maxSize) {
        if (path == null || !new File(path).exists()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxSize || bounds.outHeight / (sample * 2) >= maxSize) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) return null;

        int rotation = readRotation(path);
        if (rotation == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) bitmap.recycle();
        return rotated;
    }

    private static int readRotation(String path) {
        try {
            int orientation = new ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    public static void deleteIfOwned(Context context, String path) {
        if (path == null) return;
        File file = new File(path);
        File dir = getPhotoDir(context);
        if (dir.equals(file.getParentFile()) && file.exists()) {
            file.delete();
        }
    }
}
