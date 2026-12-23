package com.hakan.seslikomut;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** Fotoğrafı küçültüp doğru yöne çevirir ve gönderime hazırlar. */
public class Resim {
    static String hazirla(Context c, Uri u) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream g = c.getContentResolver().openInputStream(u)) {
            BitmapFactory.decodeStream(g, null, o);
        }
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1600) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        Bitmap b;
        try (InputStream g = c.getContentResolver().openInputStream(u)) {
            b = BitmapFactory.decodeStream(g, null, o);
        }
        if (b == null) throw new Exception("Resim okunamadı");
        return kodla(dondur(c, u, b));
    }

    static String kodla(Bitmap b) {
        ByteArrayOutputStream t = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 80, t);
        return Base64.encodeToString(t.toByteArray(), Base64.NO_WRAP);
    }

    private static Bitmap dondur(Context c, Uri u, Bitmap b) {
        try (InputStream g = c.getContentResolver().openInputStream(u)) {
            int yon = new ExifInterface(g).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int aci = yon == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : yon == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : yon == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (aci == 0) return b;
            Matrix m = new Matrix();
            m.postRotate(aci);
            return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        } catch (Exception e) {
            return b;
        }
    }
}
