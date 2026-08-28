package com.simats.scvbt.network;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.simats.scvbt.BuildConfig;
import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.utils.SessionManager;

import org.json.JSONObject;

import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AuthApi {
    public interface JsonMapper<T> { T map(JSONObject data) throws Exception; }
    public interface Callback<T> { void onSuccess(T value); void onError(ApiException error); }

    private static volatile AuthApi instance;
    private final Context context;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object refreshLock = new Object();
    private final Map<String, JSONObject> cache = java.util.Collections.synchronizedMap(new HashMap<>());

    public void clearCache() {
        cache.clear();
    }

    public static AuthApi get(Context context) {
        if (instance == null) synchronized (AuthApi.class) {
            if (instance == null) instance = new AuthApi(context.getApplicationContext());
        }
        return instance;
    }

    private AuthApi(Context context) { this.context = context; }

    public void register(String name, String email, String password, String confirm, UserRole role,
                         String rollNumber, String degree, String institutionCode, String location,
                         Callback<String> callback) {
        JSONObject body = json("fullName", name, "email", email, "password", password,
                "confirmPassword", confirm, "role", role.name());
        if (role == UserRole.STUDENT) {
            try {
                body.put("rollNumber", rollNumber);
                body.put("degree", degree);
            } catch (Exception ignored) { }
        } else if (role == UserRole.UNIVERSITY) {
            try {
                body.put("institutionName", name);
                body.put("institutionCode", institutionCode);
                body.put("location", location);
            } catch (Exception ignored) { }
        }
        execute(() -> request("auth/register", body, false).getJSONObject("data").getString("email"), callback);
    }

    public void verifyEmail(String email, String otp, Callback<Void> callback) {
        execute(() -> { request("auth/verify-email", json("email", email, "otp", otp), false); return null; }, callback);
    }

    public void resendEmailOtp(String email, Callback<Void> callback) {
        execute(() -> { request("auth/resend-otp", json("email", email), false); return null; }, callback);
    }

    public void login(String email, String password, Callback<AuthSession> callback) {
        clearCache();
        execute(() -> parseSession(request("auth/login", json("email", email, "password", password,
                "deviceName", deviceName()), false).getJSONObject("data")), callback);
    }

    public void forgotPassword(String email, Callback<Void> callback) {
        execute(() -> { request("auth/forgot-password", json("email", email), false); return null; }, callback);
    }

    public void verifyResetOtp(String email, String otp, Callback<String> callback) {
        execute(() -> request("auth/verify-reset-otp", json("email", email, "otp", otp), false)
                .getJSONObject("data").getString("resetToken"), callback);
    }

    public void resetPassword(String token, String password, String confirm, Callback<Void> callback) {
        execute(() -> { request("auth/reset-password", json("resetToken", token,
                "newPassword", password, "confirmPassword", confirm), false); return null; }, callback);
    }

    public void logout(Callback<Void> callback) {
        clearCache();
        execute(() -> {
            try {
                if (SessionManager.hasSession(context) && !SessionManager.accessTokenFresh(context)) refreshSession();
                String refresh = SessionManager.refreshToken(context);
                if (refresh != null) request("auth/logout", json("refreshToken", refresh), true);
            } finally { SessionManager.clear(context); }
            return null;
        }, callback);
    }

    public void ensureFreshSession(Callback<AuthSession> callback) {
        execute(() -> {
            if (!SessionManager.hasSession(context)) throw new ApiException("Your session has ended.", 401, null);
            if (SessionManager.accessTokenFresh(context)) return null;
            return refreshSession();
        }, callback);
    }

    public void get(String path, boolean authenticated, Callback<JSONObject> callback) {
        execute(() -> {
            if (cache.containsKey(path)) {
                return cache.get(path);
            }
            JSONObject data = request("GET", path, null, authenticated).getJSONObject("data");
            cache.put(path, data);
            return data;
        }, callback);
    }

    public void post(String path, JSONObject body, boolean authenticated, Callback<JSONObject> callback) {
        clearCache();
        execute(() -> request("POST", path, body, authenticated).getJSONObject("data"), callback);
    }

    public void patch(String path, JSONObject body, boolean authenticated, Callback<JSONObject> callback) {
        clearCache();
        execute(() -> request("PATCH", path, body, authenticated).getJSONObject("data"), callback);
    }

    public <T> void get(String path, boolean authenticated, JsonMapper<T> mapper, Callback<T> callback) {
        execute(() -> {
            JSONObject data;
            if (cache.containsKey(path)) {
                data = cache.get(path);
            } else {
                data = request("GET", path, null, authenticated).getJSONObject("data");
                cache.put(path, data);
            }
            return mapper.map(data);
        }, callback);
    }

    public <T> void post(String path, JSONObject body, boolean authenticated, JsonMapper<T> mapper, Callback<T> callback) {
        clearCache();
        execute(() -> mapper.map(request("POST", path, body, authenticated).getJSONObject("data")), callback);
    }

    public void put(String path, JSONObject body, boolean authenticated, Callback<JSONObject> callback) {
        clearCache();
        execute(() -> request("PUT", path, body, authenticated).getJSONObject("data"), callback);
    }

    public void multipartFile(String path, Uri uri, String fieldName, boolean authenticated, Callback<JSONObject> callback) {
        clearCache();
        execute(() -> multipart(path, uri, fieldName, authenticated).getJSONObject("data"), callback);
    }

    public void download(String path, String fileName, Callback<File> callback) {
        execute(() -> downloadFile(path, fileName), callback);
    }

    public void downloadToUri(String path, Uri destination, Callback<Void> callback) {
        execute(() -> { downloadIntoUri(path, destination); return null; }, callback);
    }

    private JSONObject request(String path, JSONObject body, boolean authenticated) throws Exception {
        return request("POST", path, body, authenticated);
    }

    private JSONObject request(String method, String path, JSONObject body, boolean authenticated) throws Exception {
        if (authenticated && !SessionManager.accessTokenFresh(context)) refreshSession();
        JSONObject response = raw(method, path, body, authenticated ? SessionManager.accessToken(context) : null);
        if (authenticated && response.optInt("_status") == 401) {
            refreshSession();
            response = raw(method, path, body, SessionManager.accessToken(context));
        }
        int status = response.optInt("_status");
        if (status < 200 || status >= 300 || !response.optBoolean("success")) throw apiError(response, status);
        return response;
    }

    private AuthSession refreshSession() throws Exception {
        synchronized (refreshLock) {
            if (SessionManager.accessTokenFresh(context)) return null;
            String refresh = SessionManager.refreshToken(context);
            if (refresh == null) throw new ApiException("Your session has ended.", 401, null);
            try {
                JSONObject response = raw("POST", "auth/refresh", json("refreshToken", refresh,
                        "deviceName", deviceName()), null);
                int status = response.optInt("_status");
                if (status < 200 || status >= 300 || !response.optBoolean("success")) throw apiError(response, status);
                AuthSession session = parseSession(response.getJSONObject("data"));
                SessionManager.save(context, session);
                return session;
            } catch (Exception exception) {
                SessionManager.clear(context);
                throw exception;
            }
        }
    }

    private JSONObject raw(String method, String path, JSONObject body, String accessToken) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + path).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(15_000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (accessToken != null) connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        if (body != null) {
            connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) text.append(line);
        }
        connection.disconnect();
        JSONObject result = text.length() == 0 ? new JSONObject() : new JSONObject(text.toString());
        result.put("_status", status);
        return result;
    }

    private JSONObject multipart(String path, Uri uri, String fieldName, boolean authenticated) throws Exception {
        if (authenticated && !SessionManager.accessTokenFresh(context)) refreshSession();
        JSONObject response = rawMultipart(path, uri, fieldName, authenticated ? SessionManager.accessToken(context) : null);
        if (authenticated && response.optInt("_status") == 401) {
            refreshSession();
            response = rawMultipart(path, uri, fieldName, SessionManager.accessToken(context));
        }
        int status = response.optInt("_status");
        if (status < 200 || status >= 300 || !response.optBoolean("success")) throw apiError(response, status);
        return response;
    }

    private JSONObject rawMultipart(String path, Uri uri, String fieldName, String accessToken) throws Exception {
        String boundary = "----SCVBT" + System.currentTimeMillis();
        HttpURLConnection connection = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + path).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(25_000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (accessToken != null) connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        connection.setDoOutput(true);
        String name = displayName(uri);
        String mime = context.getContentResolver().getType(uri);
        if (mime == null || mime.isEmpty()) mime = "application/octet-stream";
        try (OutputStream out = connection.getOutputStream(); InputStream in = context.getContentResolver().openInputStream(uri)) {
            out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + name + "\"\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            if (in != null) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            }
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        }
        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) text.append(line);
        }
        connection.disconnect();
        JSONObject result = text.length() == 0 ? new JSONObject() : new JSONObject(text.toString());
        result.put("_status", status);
        return result;
    }

    private void downloadIntoUri(String path, Uri destination) throws Exception {
        if (!SessionManager.accessTokenFresh(context)) refreshSession();
        HttpURLConnection connection = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + path).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(30_000);
        connection.setRequestProperty("Authorization", "Bearer " + SessionManager.accessToken(context));
        int status = connection.getResponseCode();
        if (status < 200 || status >= 300) {
            JSONObject error = new JSONObject();
            error.put("_status", status);
            throw apiError(error, status);
        }
        try (InputStream in = connection.getInputStream(); OutputStream out = context.getContentResolver().openOutputStream(destination)) {
            if (out == null) throw new ApiException("Unable to open selected file.", 0, null);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
        connection.disconnect();
    }

    private File downloadFile(String path, String fileName) throws Exception {
        if (!SessionManager.accessTokenFresh(context)) refreshSession();
        HttpURLConnection connection = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + path).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(30_000);
        connection.setRequestProperty("Authorization", "Bearer " + SessionManager.accessToken(context));
        int status = connection.getResponseCode();
        if (status < 200 || status >= 300) {
            InputStream stream = connection.getErrorStream();
            StringBuilder text = new StringBuilder();
            if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = reader.readLine()) != null) text.append(line);
            }
            JSONObject error = text.length() == 0 ? new JSONObject() : new JSONObject(text.toString());
            error.put("_status", status);
            throw apiError(error, status);
        }
        File file = new File(context.getCacheDir(), fileName);
        try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
        connection.disconnect();
        return file;
    }

    private String displayName(Uri uri) {
        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) name = cursor.getString(index);
            }
        } catch (Exception ignored) { }
        return name == null || name.isEmpty() ? "upload.csv" : name.replaceAll("[\\\\/\\r\\n]", "_");
    }

    private AuthSession parseSession(JSONObject data) throws Exception {
        JSONObject user = data.getJSONObject("user");
        UserRole role;
        try { role = UserRole.valueOf(user.getString("role")); }
        catch (IllegalArgumentException exception) { throw new ApiException("Unsupported account role.", 500, null); }
        return new AuthSession(data.getString("accessToken"), data.getString("refreshToken"),
                System.currentTimeMillis() / 1000L + data.getLong("expiresIn"), user.getString("id"),
                user.getString("fullName"), user.getString("email"), role);
    }

    private ApiException apiError(JSONObject response, int status) {
        Map<String, String> errors = new HashMap<>();
        JSONObject fields = response.optJSONObject("errors");
        if (fields != null) {
            Iterator<String> keys = fields.keys();
            while (keys.hasNext()) { String key = keys.next(); errors.put(key, fields.optString(key)); }
        }
        String message = response.optString("message", status == 0
                ? "Unable to reach SCVBT. Check your connection and try again."
                : "The request could not be completed.");
        return new ApiException(message, status, errors);
    }

    private <T> void execute(Task<T> task, Callback<T> callback) {
        executor.execute(() -> {
            try { T value = task.run(); main.post(() -> callback.onSuccess(value)); }
            catch (ApiException exception) { main.post(() -> callback.onError(exception)); }
            catch (Exception exception) { main.post(() -> callback.onError(new ApiException(
                    "Unable to reach SCVBT. Check your connection and try again.", 0, null))); }
        });
    }

    public static JSONObject json(Object... values) {
        JSONObject object = new JSONObject();
        for (int index = 0; index < values.length; index += 2) {
            try { object.put((String) values[index], values[index + 1]); }
            catch (Exception ignored) { }
        }
        return object;
    }
    private static String deviceName() { return Build.MANUFACTURER + " " + Build.MODEL; }
    private interface Task<T> { T run() throws Exception; }
}
