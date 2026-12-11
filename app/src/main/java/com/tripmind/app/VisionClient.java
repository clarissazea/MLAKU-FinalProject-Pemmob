package com.tripmind.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Build;
import android.util.Base64;
import android.util.Log;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Only sends a photo after explicit UI confirmation; no API key in APK. */
public final class VisionClient {
    private static final String TAG = "MlakuVision";
    private static final int MAX_IMAGE_DIM = 1280;
    private static final int MAX_JPEG_BYTES = 2_500_000;
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 90_000;

    public static final class Result {
        public final boolean recognized;
        public final String placeId;
        public final String name;
        public final String description;
        public final String category;
        public final String location;
        public final String message;
        public final String error;

        public Result(boolean recognized, String placeId, String name, String description, String category, String location, String message, String error) {
            this.recognized = recognized;
            this.placeId = placeId == null ? "" : placeId;
            this.name = name == null ? "" : name;
            this.description = description == null ? "" : description;
            this.category = category == null ? "" : category;
            this.location = location == null ? "" : location;
            this.message = message == null ? "" : message;
            this.error = error;
        }

        public static Result error(String errorMessage) {
            return new Result(false, "", "", "", "", "", errorMessage, errorMessage);
        }
    }

    public interface Callback {
        void done(Result result);
    }

    private VisionClient() {}

    public static void identify(String base, Bitmap image, Callback callback) {
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                byte[] jpegBytes = prepareJpeg(image);
                String encodedImage = Base64.encodeToString(jpegBytes, Base64.NO_WRAP);

                JSONArray catalog = new JSONArray();
                for (TripPlanner.Place place : TripPlanner.PLACES) {
                    JSONObject p = new JSONObject();
                    p.put("id", place.id);
                    p.put("name", place.name);
                    p.put("category", place.category);
                    p.put("area", place.area);
                    catalog.put(p);
                }

                JSONObject payload = new JSONObject();
                payload.put("image", encodedImage);
                payload.put("mimeType", "image/jpeg");
                payload.put("catalog", catalog);

                byte[] bodyBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                String endpoint = base.replaceAll("/+$", "") + "/api/vision";
                Log.d(TAG, "POST /api/vision jpegBytes=" + jpegBytes.length + " payloadBytes=" + bodyBytes.length);

                c = (HttpURLConnection) new URL(endpoint).openConnection();
                c.setConnectTimeout(CONNECT_TIMEOUT_MS);
                c.setReadTimeout(READ_TIMEOUT_MS);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(bodyBytes.length);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setRequestProperty("Accept", "application/json");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(bodyBytes);
                }

                int status = c.getResponseCode();
                String rawBody = readStream(status < 400 ? c.getInputStream() : c.getErrorStream());
                Log.d(TAG, "Response /api/vision HTTP " + status);

                if (status != 200) {
                    String detail = "HTTP " + status;
                    try {
                        if (!rawBody.isEmpty()) {
                            detail = new JSONObject(rawBody).optString("error", detail);
                        }
                    } catch (Exception ignored) {
                    }
                    Log.w(TAG, "Vision error HTTP " + status + ": " + detail);
                    callback.done(Result.error("Identifikasi belum berhasil. " + detail));
                    return;
                }

                JSONObject json = new JSONObject(rawBody);
                String id = json.optString("placeId", "").trim();
                TripPlanner.Place matched = id.isEmpty() ? null : TripPlanner.find(id);
                if (matched == null) {
                    id = "";
                }

                String name = json.optString("name", "").trim();
                String description = json.optString("description", "").trim();
                String category = json.optString("category", "").trim();
                String location = json.optString("location", "").trim();
                String message = json.optString("message", "").trim();
                boolean recognized = json.optBoolean("recognized", !id.isEmpty() || !name.isEmpty());

                if (matched != null) {
                    recognized = true;
                    if (name.isEmpty()) name = matched.name;
                    if (category.isEmpty()) category = matched.category;
                    if (location.isEmpty()) location = matched.area + ", Surabaya";
                    if (description.isEmpty()) description = message;
                } else if (recognized && name.isEmpty()) {
                    recognized = false;
                }

                if (!recognized && message.isEmpty()) {
                    message = "Destinasi pada foto belum dapat dikenali.";
                }
                callback.done(new Result(recognized, id, name, description, category, location, message, null));
            } catch (ConnectException | UnknownHostException e) {
                Log.w(TAG, "Connection error: " + e.getClass().getSimpleName());
                callback.done(Result.error("Server AI tidak terhubung. Jalankan backend dan periksa alamatnya di Pengaturan server AI."));
            } catch (SocketTimeoutException e) {
                Log.w(TAG, "Timeout contacting backend");
                callback.done(Result.error("Server AI terlalu lama merespons. Periksa koneksi dan coba lagi."));
            } catch (Exception e) {
                Log.w(TAG, "Vision failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                String msg = e.getMessage() == null || e.getMessage().isEmpty() ? "Periksa backend dan Gemini." : e.getMessage();
                callback.done(Result.error("Identifikasi belum berhasil. " + msg));
            } finally {
                if (c != null) c.disconnect();
            }
        }, "Mlaku-vision").start();
    }

    private static byte[] prepareJpeg(Bitmap source) throws IOException {
        if (source == null || source.isRecycled()) {
            throw new IOException("Foto belum dipilih atau sudah tidak tersedia.");
        }
        Bitmap working = source;
        boolean ownsWorking = false;
        try {
            if (Build.VERSION.SDK_INT >= 26 && working.getConfig() == Bitmap.Config.HARDWARE) {
                Bitmap copy = working.copy(Bitmap.Config.ARGB_8888, false);
                if (copy == null) throw new IOException("Gagal menyiapkan gambar untuk kompresi.");
                working = copy;
                ownsWorking = true;
            }

            int width = working.getWidth();
            int height = working.getHeight();
            if (width <= 0 || height <= 0) {
                throw new IOException("Ukuran foto tidak valid.");
            }
            int maxDim = Math.max(width, height);
            if (maxDim > MAX_IMAGE_DIM) {
                float scale = (float) MAX_IMAGE_DIM / maxDim;
                int targetW = Math.max(1, Math.round(width * scale));
                int targetH = Math.max(1, Math.round(height * scale));
                Bitmap scaled = Bitmap.createScaledBitmap(working, targetW, targetH, true);
                if (scaled != working) {
                    if (ownsWorking) working.recycle();
                    working = scaled;
                    ownsWorking = true;
                }
            }

            if (working.hasAlpha()) {
                Bitmap opaque = Bitmap.createBitmap(working.getWidth(), working.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(opaque);
                canvas.drawColor(Color.WHITE);
                canvas.drawBitmap(working, 0f, 0f, null);
                if (ownsWorking) working.recycle();
                working = opaque;
                ownsWorking = true;
            }

            int[] qualities = {80, 65, 50, 35};
            byte[] jpegBytes = null;
            for (int quality : qualities) {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                if (!working.compress(Bitmap.CompressFormat.JPEG, quality, data)) {
                    throw new IOException("Gagal mengompresi foto ke JPEG.");
                }
                jpegBytes = data.toByteArray();
                if (jpegBytes.length <= MAX_JPEG_BYTES) {
                    break;
                }
            }
            if (jpegBytes == null || jpegBytes.length > MAX_JPEG_BYTES) {
                throw new IOException("Foto terlalu besar. Pilih gambar yang lebih kecil.");
            }
            if (jpegBytes.length < 3 || jpegBytes[0] != (byte) 0xFF || jpegBytes[1] != (byte) 0xD8 || jpegBytes[2] != (byte) 0xFF) {
                throw new IOException("Hasil kompresi bukan JPEG yang valid.");
            }
            return jpegBytes;
        } finally {
            if (ownsWorking && working != null && !working.isRecycled()) {
                working.recycle();
            }
        }
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
