package com.yuansu.gif;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String TAG = "YuanSuGif";
    private static final String APP_HOST = "app.local";
    private static final int REQUEST_PICK_VIDEO = 1001;
    private static final int REQUEST_IMPORT_IMAGE = 1002;
    private static final int REQUEST_IMPORT_VIDEO = 1003;
    private static final String[] IMAGE_MIME_TYPES = {
            "image/gif", "image/jpeg", "image/png", "image/webp",
            "image/bmp", "image/heic", "image/heif", "image/avif"
    };
    private static final String[] VIDEO_MIME_TYPES = {
            "video/mp4", "video/quicktime", "video/webm",
            "video/x-matroska", "video/3gpp", "video/x-msvideo", "video/mpeg"
    };

    private WebView webView;
    private View loadingOverlay;
    private GifStore gifStore;
    private ValueCallback<Uri[]> filePathCallback;
    private final GifBridge bridge = new GifBridge();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<String> pendingScripts = new ArrayList<>();
    private boolean pageReady;
    private static final String EXTRA_SHARE_HANDLED = "com.yuansu.gif.SHARE_HANDLED";
    private static final String SHARE_PREFS = "incoming_share_v1";
    private static final String KEY_SHARE_SIGNATURE = "signature";
    private static final String KEY_SHARE_TIME = "time";
    private static final long SHARE_REPLAY_WINDOW_MS = 60_000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(10, 12, 14));
        getWindow().setNavigationBarColor(Color.rgb(10, 12, 14));
        gifStore = new GifStore(this);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(10, 12, 14));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString() + " YuanSuGif/1.0");

        webView.addJavascriptInterface(bridge, "AndroidBridge");
        webView.setWebViewClient(new LocalClient());
        webView.setWebChromeClient(new LocalChromeClient());

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(10, 12, 14));
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadingOverlay = buildLoadingOverlay();
        root.addView(loadingOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        mainHandler.postDelayed(this::hideLoadingOverlay, 12000);
        webView.loadUrl("https://" + APP_HOST + "/index.html");
        handleIncomingMedia(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingMedia(intent);
    }

    /**
     * 其它应用「分享」或「用其它应用打开」视频时，应用会被拉起或切到前台。
     * 这里在临时读取授权还有效的时候，立刻把视频复制进私密作品库。
     */
    private void handleIncomingMedia(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        boolean shared = Intent.ACTION_SEND.equals(action)
                || Intent.ACTION_SEND_MULTIPLE.equals(action)
                || Intent.ACTION_VIEW.equals(action);
        if (!shared) return;
        if (intent.getBooleanExtra(EXTRA_SHARE_HANDLED, false)) return;
        intent.putExtra(EXTRA_SHARE_HANDLED, true);

        List<Uri> uris = collectSharedUris(intent);
        if (uris.isEmpty()) {
            Toast.makeText(this, "没有收到可用的视频。", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isShareReplay(uris)) return;
        importSharedMedia(uris);
    }

    /**
     * 分享拉起应用后，如果用户退到后台再回到这个任务，系统偶尔会把同一个
     * 分享 Intent 再投递一次。成功接收过的同一批 URI 在一分钟内直接忽略，
     * 避免作品库里出现重复条目；超过窗口再分享同一个视频仍然可以正常导入。
     */
    private boolean isShareReplay(List<Uri> uris) {
        String signature = shareSignature(uris);
        android.content.SharedPreferences prefs =
                getSharedPreferences(SHARE_PREFS, MODE_PRIVATE);
        String last = prefs.getString(KEY_SHARE_SIGNATURE, "");
        long lastTime = prefs.getLong(KEY_SHARE_TIME, 0L);
        return signature.equals(last)
                && System.currentTimeMillis() - lastTime < SHARE_REPLAY_WINDOW_MS;
    }

    private void markShareHandled(List<Uri> uris) {
        android.content.SharedPreferences prefs =
                getSharedPreferences(SHARE_PREFS, MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_SHARE_SIGNATURE, shareSignature(uris))
                .putLong(KEY_SHARE_TIME, System.currentTimeMillis())
                .apply();
    }

    private static String shareSignature(List<Uri> uris) {
        List<String> values = new ArrayList<>();
        for (Uri uri : uris) values.add(uri.toString());
        java.util.Collections.sort(values);
        return String.join("|", values);
    }

    private List<Uri> collectSharedUris(Intent intent) {
        List<Uri> uris = new ArrayList<>();
        ClipData clip = intent.getClipData();
        if (clip != null) {
            for (int index = 0; index < clip.getItemCount(); index++) {
                Uri uri = clip.getItemAt(index).getUri();
                if (uri != null && !uris.contains(uri)) uris.add(uri);
            }
        }
        Uri stream = extraStreamUri(intent);
        if (stream != null && !uris.contains(stream)) uris.add(stream);
        for (Uri uri : extraStreamList(intent)) {
            if (uri != null && !uris.contains(uri)) uris.add(uri);
        }
        Uri data = intent.getData();
        if (data != null && !uris.contains(data)) uris.add(data);
        return uris;
    }

    @SuppressWarnings("deprecation")
    private Uri extraStreamUri(Intent intent) {
        Object value;
        if (Build.VERSION.SDK_INT >= 33) {
            value = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
        } else {
            value = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        }
        return value instanceof Uri ? (Uri) value : null;
    }

    @SuppressWarnings("deprecation")
    private List<Uri> extraStreamList(Intent intent) {
        List<Uri> uris = new ArrayList<>();
        ArrayList<?> values;
        if (Build.VERSION.SDK_INT >= 33) {
            values = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri.class);
        } else {
            values = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
        }
        if (values == null) return uris;
        for (Object value : values) {
            if (value instanceof Uri) uris.add((Uri) value);
        }
        return uris;
    }

    private void importSharedMedia(List<Uri> uris) {
        String toast = uris.size() == 1
                ? "正在接收视频…"
                : "正在接收 " + uris.size() + " 个视频…";
        Toast.makeText(this, toast, Toast.LENGTH_SHORT).show();
        io.execute(() -> {
            JSONArray names = new JSONArray();
            int success = 0;
            int failed = 0;
            String lastError = null;
            for (Uri uri : uris) {
                try {
                    String displayName = queryDisplayName(uri, "收到的视频.mp4");
                    String saved = gifStore.importFrom(this, uri, displayName);
                    names.put(saved);
                    success += 1;
                    Log.d(TAG, "received shared media: " + saved);
                } catch (SecurityException denied) {
                    failed += 1;
                    lastError = "无法读取这个视频（分享方没有授予读取权限），请重新分享一次。";
                    Log.w(TAG, "receive shared media denied: " + uri, denied);
                } catch (Exception error) {
                    failed += 1;
                    lastError = error.getMessage();
                    Log.w(TAG, "receive shared media failed: " + uri, error);
                }
            }
            if (success > 0) markShareHandled(uris);
            String message;
            if (success > 0) {
                message = failed > 0
                        ? "已接收 " + success + " 个，失败 " + failed + " 个"
                        : "已接收 " + success + " 个作品，已加入作品库";
            } else {
                message = lastError == null ? "接收失败，无法读取这个视频" : lastError;
            }
            callJs("window.onExternalMediaImported(" + (success > 0) + ","
                    + JSONObject.quote(message) + "," + names.toString() + ")");
        });
    }

    /**
     * 页面还没加载完时先缓存脚本，onPageFinished 后再统一执行，
     * 这样冷启动被分享拉起也不会丢掉「已接收」的提示和作品库刷新。
     */
    private void callJs(String script) {
        mainHandler.post(() -> {
            if (webView == null) return;
            if (!pageReady) {
                synchronized (pendingScripts) {
                    pendingScripts.add(script);
                }
                return;
            }
            webView.evaluateJavascript(script, null);
        });
    }

    private void flushPendingScripts() {
        List<String> scripts;
        synchronized (pendingScripts) {
            if (pendingScripts.isEmpty()) return;
            scripts = new ArrayList<>(pendingScripts);
            pendingScripts.clear();
        }
        for (String script : scripts) {
            if (webView == null) return;
            webView.evaluateJavascript(script, null);
        }
    }

    private View buildLoadingOverlay() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.rgb(10, 12, 14));

        ProgressBar spinner = new ProgressBar(this);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(Color.rgb(215, 255, 99)));
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(dp(30), dp(30));
        box.addView(spinner, spinnerParams);

        TextView title = new TextView(this);
        title.setText("原速 GIF");
        title.setTextColor(Color.rgb(242, 244, 234));
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(20);
        box.addView(title, titleParams);

        TextView subtitle = new TextView(this);
        subtitle.setText("正在准备本地转换引擎…");
        subtitle.setTextColor(Color.rgb(147, 154, 144));
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(8);
        box.addView(subtitle, subtitleParams);
        return box;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideLoadingOverlay() {
        if (loadingOverlay == null || loadingOverlay.getVisibility() != View.VISIBLE) {
            return;
        }
        loadingOverlay.animate()
                .alpha(0f)
                .setDuration(260)
                .withEndAction(() -> {
                    if (loadingOverlay != null) {
                        loadingOverlay.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_PICK_VIDEO) {
            Uri uri = resultCode == RESULT_OK && data != null ? data.getData() : null;
            deliverPickedVideo(uri);
            return;
        }
        if (requestCode == REQUEST_IMPORT_IMAGE || requestCode == REQUEST_IMPORT_VIDEO) {
            List<Uri> uris = collectImportUris(data);
            if (resultCode == RESULT_OK && !uris.isEmpty()) {
                importMedia(uris);
            } else {
                importCallback(false, "已取消导入", new JSONArray());
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    /**
     * The Photo Picker grants the activity a temporary content URI, but the
     * WebView renderer is a different process and cannot read it reliably.
     * Copy the chosen video into the app cache and hand WebView a local file URI.
     */
    private void deliverPickedVideo(Uri uri) {
        final ValueCallback<Uri[]> callback = filePathCallback;
        filePathCallback = null;
        if (callback == null) return;
        if (uri == null) {
            callback.onReceiveValue(null);
            return;
        }
        final String displayName = queryDisplayName(uri);
        io.execute(() -> {
            File target = null;
            try {
                String name = displayName == null ? "video.mp4" : displayName;
                String extension = "mp4";
                int dot = name.lastIndexOf('.');
                if (dot >= 0 && dot < name.length() - 1) {
                    extension = name.substring(dot + 1).replaceAll("[^A-Za-z0-9]", "");
                    if (extension.isEmpty()) extension = "mp4";
                }
                target = new File(getCacheDir(), "picked-videos/" + safeCacheName(name, extension));
                File parent = target.getParentFile();
                if (parent != null) {
                    if (parent.exists()) {
                        File[] old = parent.listFiles();
                        if (old != null) {
                            for (File file : old) file.delete();
                        }
                    }
                    if (!parent.isDirectory()) parent.mkdirs();
                }
                try (InputStream input = getContentResolver().openInputStream(uri);
                     FileOutputStream output = new FileOutputStream(target)) {
                    if (input == null) throw new IOException("无法读取视频");
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                    }
                }
                final Uri local = Uri.fromFile(target);
                mainHandler.post(() -> callback.onReceiveValue(new Uri[]{local}));
            } catch (Exception error) {
                if (target != null) target.delete();
                mainHandler.post(() -> {
                    callback.onReceiveValue(null);
                    Toast.makeText(MainActivity.this, "无法读取所选视频，请重试。", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private String safeCacheName(String name, String fallbackExtension) {
        String safe = name == null ? "" : new File(name).getName();
        safe = safe.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
        if (safe.isEmpty()) safe = "video." + fallbackExtension;
        if (safe.length() > 80) {
            int dot = safe.lastIndexOf('.');
            String extension = dot >= 0 ? safe.substring(dot) : "." + fallbackExtension;
            safe = safe.substring(0, Math.max(1, 80 - extension.length())) + extension;
        }
        return safe;
    }

    private List<Uri> collectImportUris(Intent data) {
        List<Uri> uris = new ArrayList<>();
        if (data == null) return uris;
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int index = 0; index < clip.getItemCount(); index++) {
                Uri uri = clip.getItemAt(index).getUri();
                if (uri != null && !uris.contains(uri)) uris.add(uri);
            }
        }
        Uri single = data.getData();
        if (single != null && !uris.contains(single)) uris.add(single);
        return uris;
    }

    private void importMedia(List<Uri> uris) {
        io.execute(() -> {
            JSONArray names = new JSONArray();
            int success = 0;
            int failed = 0;
            String lastError = null;
            for (Uri uri : uris) {
                try {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // Copying starts immediately, so the temporary grant is enough.
                    }
                    String displayName = queryDisplayName(uri);
                    String name = gifStore.importFrom(this, uri, displayName);
                    names.put(name);
                    success += 1;
                } catch (Exception error) {
                    failed += 1;
                    lastError = error.getMessage();
                }
            }
            String message;
            if (success > 0) {
                message = failed > 0
                        ? "已导入 " + success + " 个，失败 " + failed + " 个"
                        : "已导入 " + success + " 个作品";
            } else {
                message = lastError == null ? "导入失败" : lastError;
            }
            importCallback(success > 0, message, names);
        });
    }

    private boolean launchMediaPicker(int requestCode, String mime, String[] mimeTypes,
                                      boolean video, boolean multiple) {
        Uri collection = video
                ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        if (Build.VERSION.SDK_INT >= 33) {
            Intent picker = new Intent(MediaStore.ACTION_PICK_IMAGES);
            picker.setType(mime);
            picker.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            if (multiple) {
                int max = Math.min(20, MediaStore.getPickImagesMaxLimit());
                picker.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, Math.max(2, max));
            }
            picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (startPicker(picker, requestCode)) return true;
        }
        Intent gallery = new Intent(Intent.ACTION_PICK);
        gallery.setDataAndType(collection, mime);
        gallery.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        gallery.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple);
        gallery.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return startPicker(gallery, requestCode);
    }

    private boolean startPicker(Intent intent, int requestCode) {
        try {
            if (intent.resolveActivity(getPackageManager()) == null) return false;
            startActivityForResult(intent, requestCode);
            return true;
        } catch (Exception error) {
            Log.w(TAG, "start media picker failed", error);
            return false;
        }
    }

    private String queryDisplayName(Uri uri) {
        return queryDisplayName(uri, "导入的GIF.gif");
    }

    private String queryDisplayName(Uri uri, String fallback) {
        try (Cursor cursor = getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.trim().isEmpty()) return name;
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private void importCallback(boolean ok, String message, JSONArray names) {
        String namesLiteral = names == null ? "[]" : names.toString();
        String script = "window.onMediaImported(" + ok + ","
                + JSONObject.quote(message) + "," + namesLiteral + ")";
        mainHandler.post(() -> {
            if (webView != null) webView.evaluateJavascript(script, null);
        });
    }

    @Override
    public void onBackPressed() {
        if (bridge.isBusy()) {
            Toast.makeText(this, "正在处理，请稍候…", Toast.LENGTH_SHORT).show();
            return;
        }
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        webView.evaluateJavascript(
                "(window.androidBack && window.androidBack()) ? '1' : '0'",
                value -> {
                    if (!"\"1\"".equals(value)) {
                        finish();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        bridge.cancelSave();
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.destroy();
            webView = null;
        }
        io.shutdownNow();
        super.onDestroy();
    }

    private final class LocalClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            return uri == null || !APP_HOST.equals(uri.getHost());
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri == null || !APP_HOST.equals(uri.getHost())) {
                return null;
            }
            String path = uri.getPath();
            if (path != null && path.startsWith("/library/")) {
                return serveLibrary(uri, request);
            }
            if (path != null && path.startsWith("/thumb/")) {
                return serveThumbnail(uri);
            }
            return serveAsset(path);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            pageReady = true;
            flushPendingScripts();
            mainHandler.postDelayed(MainActivity.this::hideLoadingOverlay, 120);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request,
                                    android.webkit.WebResourceError error) {
            Log.w(TAG, "web error: " + request.getUrl() + " " + error.getDescription());
        }
    }

    private final class LocalChromeClient extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(null);
            }
            filePathCallback = callback;
            boolean launched = launchMediaPicker(
                    REQUEST_PICK_VIDEO, "video/*", VIDEO_MIME_TYPES, true, false);
            if (!launched) {
                filePathCallback = null;
                callback.onReceiveValue(null);
                Toast.makeText(MainActivity.this, "没有找到可用的照片选择器。", Toast.LENGTH_SHORT).show();
                return false;
            }
            return true;
        }

        @Override
        public void onPermissionRequest(PermissionRequest request) {
            request.deny();
        }

        @Override
        public boolean onConsoleMessage(ConsoleMessage message) {
            Log.d(TAG, message.message() + " @" + message.lineNumber());
            return true;
        }
    }

    private WebResourceResponse serveLibrary(Uri uri, WebResourceRequest request) {
        String name = uri.getLastPathSegment();
        File file = gifStore == null ? null : gifStore.resolve(name);
        if (file == null) return errorResponse(404);
        try {
            long length = file.length();
            long start = 0;
            long end = length - 1;
            boolean partial = false;
            String range = null;
            if (request != null) {
                for (Map.Entry<String, String> header : request.getRequestHeaders().entrySet()) {
                    if ("range".equalsIgnoreCase(header.getKey())) {
                        range = header.getValue();
                        break;
                    }
                }
            }
            if (range != null && range.toLowerCase(Locale.US).startsWith("bytes=")) {
                String spec = range.substring(6).split(",")[0].trim();
                int dash = spec.indexOf('-');
                if (dash >= 0) {
                    String startText = spec.substring(0, dash).trim();
                    String endText = spec.substring(dash + 1).trim();
                    try {
                        if (startText.isEmpty() && !endText.isEmpty()) {
                            long suffix = Long.parseLong(endText);
                            start = Math.max(0, length - suffix);
                        } else if (!startText.isEmpty()) {
                            start = Long.parseLong(startText);
                        }
                        if (!endText.isEmpty() && !startText.isEmpty()) {
                            end = Long.parseLong(endText);
                        }
                    } catch (NumberFormatException ignored) {
                        start = 0;
                        end = length - 1;
                    }
                    start = Math.max(0, Math.min(start, length - 1));
                    end = Math.max(start, Math.min(end, length - 1));
                    partial = true;
                }
            }

            InputStream stream = new FileInputStream(file);
            long skipped = 0;
            while (skipped < start) {
                long step = stream.skip(start - skipped);
                if (step <= 0) break;
                skipped += step;
            }
            if (partial) stream = new BoundedInputStream(stream, end - start + 1);
            WebResourceResponse response = new WebResourceResponse(GifStore.mimeOf(file.getName()), null, stream);
            Map<String, String> headers = new HashMap<>();
            headers.put("Cache-Control", "no-store");
            headers.put("Accept-Ranges", "bytes");
            headers.put("Content-Length", String.valueOf(end - start + 1));
            if (partial) {
                headers.put("Content-Range", "bytes " + start + "-" + end + "/" + length);
                response.setStatusCodeAndReasonPhrase(206, "Partial Content");
            }
            response.setResponseHeaders(headers);
            return response;
        } catch (IOException error) {
            return errorResponse(404);
        }
    }

    private WebResourceResponse serveThumbnail(Uri uri) {
        String name = uri.getLastPathSegment();
        if (gifStore == null || gifStore.resolve(name) == null) return errorResponse(404);
        File file = gifStore.thumbnailFile(name);
        if (!file.isFile()) return errorResponse(404);
        try {
            InputStream stream = new FileInputStream(file);
            WebResourceResponse response = new WebResourceResponse("image/jpeg", null, stream);
            Map<String, String> headers = new HashMap<>();
            headers.put("Cache-Control", "no-store");
            headers.put("Content-Length", String.valueOf(file.length()));
            response.setResponseHeaders(headers);
            return response;
        } catch (IOException error) {
            return errorResponse(404);
        }
    }

    private WebResourceResponse serveAsset(String path) {
        String clean = path == null ? "index.html" : path.replaceFirst("^/+", "");
        if (clean.isEmpty()) {
            clean = "index.html";
        }
        if (clean.contains("..") || clean.startsWith("/")) {
            return errorResponse(404);
        }

        String assetPath = "web/" + clean;
        String mime = mimeFor(clean);
        boolean textual = mime.startsWith("text/") || mime.contains("javascript")
                || mime.contains("json") || mime.contains("svg");
        try {
            InputStream stream = getAssets().open(assetPath);
            WebResourceResponse response = new WebResourceResponse(
                    mime, textual ? "UTF-8" : null, stream);
            Map<String, String> headers = new HashMap<>();
            headers.put("Cache-Control", "no-cache");
            headers.put("Access-Control-Allow-Origin", "*");
            response.setResponseHeaders(headers);
            return response;
        } catch (IOException error) {
            return errorResponse(404);
        }
    }

    private WebResourceResponse errorResponse(int code) {
        WebResourceResponse response = new WebResourceResponse(
                "text/plain", "UTF-8",
                new ByteArrayInputStream("Not found".getBytes(StandardCharsets.UTF_8)));
        response.setStatusCodeAndReasonPhrase(code, "Not Found");
        return response;
    }

    private static String mimeFor(String path) {
        String lower = path.toLowerCase(Locale.US);
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html";
        if (lower.endsWith(".css")) return "text/css";
        if (lower.endsWith(".js")) return "application/javascript";
        if (lower.endsWith(".wasm")) return "application/wasm";
        if (lower.endsWith(".json")) return "application/json";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    private static final class BoundedInputStream extends InputStream {
        private final InputStream input;
        private long remaining;

        BoundedInputStream(InputStream input, long remaining) {
            this.input = input;
            this.remaining = remaining;
        }

        @Override
        public int read() throws IOException {
            if (remaining <= 0) return -1;
            int value = input.read();
            if (value >= 0) remaining -= 1;
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            if (remaining <= 0) return -1;
            int allowed = (int) Math.min(length, remaining);
            int read = input.read(buffer, offset, allowed);
            if (read > 0) remaining -= read;
            return read;
        }

        @Override
        public void close() throws IOException {
            input.close();
        }
    }

    public final class GifBridge {
        private final Object lock = new Object();
        private FileOutputStream saveStream;
        private File tempFile;
        private String pendingName;
        private boolean saveError;
        private volatile boolean busy;

        @JavascriptInterface
        public void setBusy(boolean value) {
            busy = value;
            runOnUiThread(() -> {
                if (value) {
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            });
        }

        @JavascriptInterface
        public boolean isBusy() {
            return busy;
        }

        @JavascriptInterface
        public void toast(String message) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void beginSave(String filename) {
            synchronized (lock) {
                closeStreamLocked();
                deleteTempLocked();
                pendingName = GifStore.safeName(filename);
                saveError = false;
                try {
                    tempFile = File.createTempFile("yuansu-gif-", ".gif", getCacheDir());
                    saveStream = new FileOutputStream(tempFile);
                } catch (IOException error) {
                    saveError = true;
                    tempFile = null;
                    saveStream = null;
                }
            }
        }

        @JavascriptInterface
        public void appendSave(String base64) {
            synchronized (lock) {
                if (saveStream == null || saveError) return;
                try {
                    byte[] chunk = Base64.decode(base64, Base64.DEFAULT);
                    saveStream.write(chunk);
                } catch (IllegalArgumentException | IOException error) {
                    saveError = true;
                }
            }
        }

        @JavascriptInterface
        public void finishSave() {
            File file;
            String name;
            boolean failed;
            synchronized (lock) {
                closeStreamLocked();
                file = tempFile;
                name = pendingName;
                failed = saveError || file == null || !file.isFile() || file.length() == 0;
                tempFile = null;
                pendingName = null;
            }
            if (failed) {
                if (file != null) file.delete();
                callback(false, "保存失败，请重试。", null);
                return;
            }
            final File exportFile = file;
            final String exportName = name;
            io.execute(() -> saveToLibrary(exportFile, exportName));
        }

        @JavascriptInterface
        public void cancelSave() {
            synchronized (lock) {
                closeStreamLocked();
                deleteTempLocked();
                pendingName = null;
                saveError = false;
            }
        }

        @JavascriptInterface
        public String listGifs() {
            JSONArray array = new JSONArray();
            for (GifStore.Item entry : gifStore.listItems()) {
                try {
                    JSONObject item = new JSONObject();
                    item.put("name", entry.name);
                    item.put("folder", entry.folder);
                    item.put("type", entry.type);
                    item.put("mime", entry.mime);
                    item.put("size", entry.size);
                    item.put("modified", entry.modified);
                    item.put("thumbnail", entry.thumbnail);
                    item.put("uri", gifStore.uriFor(entry.name).toString());
                    array.put(item);
                } catch (Exception ignored) {
                }
            }
            return array.toString();
        }

        @JavascriptInterface
        public String listFolders() {
            JSONArray array = new JSONArray();
            for (String folder : gifStore.folders()) array.put(folder);
            return array.toString();
        }

        @JavascriptInterface
        public String createFolder(String name) {
            return folderResult(() -> {
                String created = gifStore.createFolder(name);
                return "name=" + created;
            });
        }

        @JavascriptInterface
        public String renameFolder(String oldName, String requested) {
            return folderResult(() -> {
                String renamed = gifStore.renameFolder(oldName, requested);
                return "name=" + renamed;
            });
        }

        @JavascriptInterface
        public String deleteFolder(String name) {
            return folderResult(() -> {
                int moved = gifStore.deleteFolder(name);
                return "moved=" + moved;
            });
        }

        @JavascriptInterface
        public String moveToFolder(String name, String folder) {
            return folderResult(() -> {
                gifStore.moveToFolder(name, folder);
                return "";
            });
        }

        private String folderResult(java.util.concurrent.Callable<String> action) {
            JSONObject result = new JSONObject();
            try {
                String extra = action.call();
                result.put("ok", true);
                if (extra != null && extra.startsWith("name=")) {
                    result.put("name", extra.substring(5));
                } else if (extra != null && extra.startsWith("moved=")) {
                    result.put("moved", Integer.parseInt(extra.substring(6)));
                }
            } catch (Exception error) {
                try {
                    result.put("ok", false);
                    result.put("error", error.getMessage() == null ? "操作失败" : error.getMessage());
                } catch (Exception ignored) {
                }
            }
            return result.toString();
        }

        @JavascriptInterface
        public String renameGif(String oldName, String requestedName) {
            JSONObject result = new JSONObject();
            try {
                String name = gifStore.rename(oldName, requestedName);
                result.put("ok", true);
                result.put("name", name);
            } catch (Exception error) {
                try {
                    result.put("ok", false);
                    result.put("error", error.getMessage() == null ? "重命名失败" : error.getMessage());
                } catch (Exception ignored) {
                }
            }
            return result.toString();
        }

        @JavascriptInterface
        public String deleteGif(String name) {
            JSONObject result = new JSONObject();
            try {
                boolean deleted = gifStore.delete(name);
                result.put("ok", deleted);
                if (!deleted) result.put("error", "文件不存在或已被删除");
            } catch (Exception error) {
                try {
                    result.put("ok", false);
                    result.put("error", "删除失败");
                } catch (Exception ignored) {
                }
            }
            return result.toString();
        }

        @JavascriptInterface
        public void pickImagesToImport() {
            runOnUiThread(() -> {
                if (!launchMediaPicker(REQUEST_IMPORT_IMAGE, "image/*", IMAGE_MIME_TYPES, false, true)) {
                    importCallback(false, "没有找到可用的照片选择器", new JSONArray());
                }
            });
        }

        @JavascriptInterface
        public void pickVideosToImport() {
            runOnUiThread(() -> {
                if (!launchMediaPicker(REQUEST_IMPORT_VIDEO, "video/*", VIDEO_MIME_TYPES, true, true)) {
                    importCallback(false, "没有找到可用的照片选择器", new JSONArray());
                }
            });
        }

        @JavascriptInterface
        public void saveMediaToGallery(String name) {
            File file = gifStore == null ? null : gifStore.resolve(name);
            if (file == null) {
                galleryCallback(false, "文件不存在或已被删除。");
                return;
            }
            io.execute(() -> {
                try {
                    GifGalleryExporter.export(MainActivity.this, file, file.getName());
                    galleryCallback(true, "已保存到手机相册。");
                } catch (Exception error) {
                    Log.w(TAG, "export media to gallery failed", error);
                    galleryCallback(false, "保存到手机失败，请重试。");
                }
            });
        }

        private void galleryCallback(boolean ok, String message) {
            String script = "window.onGallerySaved(" + ok + ","
                    + JSONObject.quote(message) + ")";
            mainHandler.post(() -> {
                if (webView != null) webView.evaluateJavascript(script, null);
            });
        }

        @JavascriptInterface
        public void playVideo(String name) {
            File file = gifStore == null ? null : gifStore.resolve(name);
            if (file == null) {
                toast("视频不存在或已被删除。");
                return;
            }
            runOnUiThread(() -> {
                Intent player = new Intent(MainActivity.this, VideoPlayerActivity.class);
                player.putExtra("name", file.getName());
                startActivity(player);
            });
        }

        @JavascriptInterface
        public void shareMedia(String name) {
            File file = gifStore == null ? null : gifStore.resolve(name);
            if (file == null) {
                toast("文件不存在或已被删除。");
                return;
            }
            final Uri uri = gifStore.uriFor(file.getName());
            final String mime = GifStore.mimeOf(file.getName());
            runOnUiThread(() -> {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(mime);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.setClipData(ClipData.newRawUri(file.getName(), uri));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(send, "分享作品"));
            });
        }

        private void closeStreamLocked() {
            if (saveStream != null) {
                try {
                    saveStream.flush();
                    saveStream.close();
                } catch (IOException ignored) {
                }
                saveStream = null;
            }
        }

        private void deleteTempLocked() {
            if (tempFile != null) {
                tempFile.delete();
                tempFile = null;
            }
        }

        private void saveToLibrary(File file, String desiredName) {
            try {
                String savedName = gifStore.save(file, desiredName);
                callback(true, "已保存到作品库", savedName);
            } catch (Exception error) {
                Log.w(TAG, "save gif failed", error);
                callback(false, "保存失败，请重试。", null);
            } finally {
                file.delete();
            }
        }

        private void callback(boolean ok, String message, String name) {
            String nameLiteral = name == null ? "null" : JSONObject.quote(name);
            String script = "window.onGifSaved(" + ok + ","
                    + JSONObject.quote(message) + "," + nameLiteral + ")";
            mainHandler.post(() -> {
                if (webView != null) {
                    webView.evaluateJavascript(script, null);
                }
            });
        }
    }
}


