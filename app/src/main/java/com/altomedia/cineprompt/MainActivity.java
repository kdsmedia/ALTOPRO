package com.altomedia.cineprompt;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.MimeTypeMap;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import org.json.JSONObject;

public class MainActivity extends Activity {

    private static final String APP_HOST = "appassets.androidplatform.net";
    private static final String START_URL = "https://" + APP_HOST + "/assets/index.html";
    private static final String APP_VERSION = "1.0.23";

    private static final int REQUEST_FILE_CHOOSER = 1001;
    private static final int REQUEST_STORAGE_PERMISSION = 1002;
    private static final int REQUEST_APP_PERMISSIONS = 1003;

    private static final String DOWNLOAD_BRIDGE_JS =
            "(function(){"
                    + "if(window.__altoNativeDownloads){return;}"
                    + "window.__altoNativeDownloads=true;"
                    + "var originalClick=HTMLAnchorElement.prototype.click;"
                    + "HTMLAnchorElement.prototype.click=function(){"
                    + "var href=this.href||'';"
                    + "var name=this.download||'download';"
                    + "if(href.indexOf('data:')===0){window.AltoNative.saveBase64(href,name);return;}"
                    + "if(href.indexOf('blob:')===0){"
                    + "fetch(href).then(function(r){return r.blob();}).then(function(b){"
                    + "var reader=new FileReader();"
                    + "reader.onload=function(){window.AltoNative.saveBase64(reader.result,name);};"
                    + "reader.readAsDataURL(b);"
                    + "}).catch(function(e){console.warn('ALTOPRO download failed',e);});"
                    + "return;}"
                    + "originalClick.call(this);"
                    + "};"
                    + "})();";

    private final Executor ioExecutor = Executors.newSingleThreadExecutor();

    private WebView webView;
    private FrameLayout rootLayout;
    private ValueCallback<Uri[]> filePathCallback;
    private String currentHost = APP_HOST;

    private byte[] pendingBytes;
    private String pendingFileName;
    private String pendingMimeType;
    private boolean googleSignInInProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFF09090B);
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(0xFF09090B);
        rootLayout.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(rootLayout);
        applySystemBarInsets();
        configureWebView();
        requestAppPermissions();

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(START_URL);
        }
    }

    private int getStatusBarFallbackHeight() {
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            return getResources().getDimensionPixelSize(resourceId);
        }
        return Math.round(24 * getResources().getDisplayMetrics().density);
    }

    private void applySystemBarInsets() {
        final int extraGap = Math.round(12 * getResources().getDisplayMetrics().density);
        rootLayout.setPadding(0, extraGap, 0, 0);
        // Android 15+ draws app content behind system bars. Pad the container below the
        // status bar and above the navigation bar so headers and chat inputs stay visible.
        rootLayout.setOnApplyWindowInsetsListener((view, insets) -> {
            int topInset;
            int bottomInset;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                topInset = bars.top;
                bottomInset = bars.bottom;
            } else {
                topInset = insets.getSystemWindowInsetTop();
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            if (topInset == 0 && Build.VERSION.SDK_INT >= 35) {
                topInset = getStatusBarFallbackHeight();
            }
            int topPadding = topInset + extraGap;
            int bottomPadding = bottomInset + extraGap;
            if (view.getPaddingTop() != topPadding || view.getPaddingBottom() != bottomPadding) {
                view.setPadding(0, topPadding, 0, bottomPadding);
            }
            return insets;
        });
        rootLayout.requestApplyInsets();
        rootLayout.post(rootLayout::requestApplyInsets);
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString() + " ALTOPRO/" + APP_VERSION);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new NativeFileBridge(), "AltoNative");
        webView.setWebViewClient(new AppWebViewClient());
        webView.setWebChromeClient(new AppWebChromeClient());
        webView.setDownloadListener(this::handleDownload);
    }

    private void requestAppPermissions() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            addPermissionIfMissing(permissions, Manifest.permission.POST_NOTIFICATIONS);
            addPermissionIfMissing(permissions, Manifest.permission.READ_MEDIA_IMAGES);
            addPermissionIfMissing(permissions, Manifest.permission.READ_MEDIA_VIDEO);
        } else {
            addPermissionIfMissing(permissions, Manifest.permission.READ_EXTERNAL_STORAGE);
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                addPermissionIfMissing(permissions, Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
        if (!permissions.isEmpty()) {
            requestPermissions(permissions.toArray(new String[0]), REQUEST_APP_PERMISSIONS);
        }
    }

    private void addPermissionIfMissing(List<String> permissions, String permission) {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(permission);
        }
    }

    private InputStream buildIndexResponse() throws IOException {
        String html;
        try (InputStream input = getAssets().open("index.html")) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = input.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            html = buffer.toString("UTF-8");
        }
        String injection = "<script id=\"cineprompt-native-config\">window.CINEPROMPT_FIREBASE_CONFIG=" + buildFirebaseConfigJson() + ";"
                + "window.CINEPROMPT_DEFAULT_SCRIPT_API_KEY=" + JSONObject.quote(BuildConfig.DEFAULT_SCRIPT_API_KEY) + ";"
                + "window.CINEPROMPT_APP_VERSION=" + JSONObject.quote(APP_VERSION) + ";</script>";
        int headEnd = html.indexOf("<head>");
        if (headEnd >= 0) {
            int insertAt = headEnd + "<head>".length();
            html = html.substring(0, insertAt) + injection + html.substring(insertAt);
        }
        return new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8));
    }

    private String buildFirebaseConfigJson() {
        try {
            JSONObject config = new JSONObject();
            String projectId = getString(R.string.project_id);
            config.put("apiKey", getString(R.string.google_api_key));
            config.put("projectId", projectId);
            config.put("authDomain", projectId + ".firebaseapp.com");
            config.put("storageBucket", getString(R.string.google_storage_bucket));
            config.put("messagingSenderId", getString(R.string.gcm_defaultSenderId));
            return config.toString();
        } catch (Exception e) {
            return "null";
        }
    }

    private void startGoogleSignIn() {
        if (googleSignInInProgress) {
            return;
        }
        final String webClientId;
        try {
            webClientId = getString(R.string.default_web_client_id);
        } catch (Exception e) {
            notifyGoogleSignInError("Konfigurasi Google tidak ditemukan.");
            return;
        }
        if (webClientId == null || webClientId.isEmpty()) {
            notifyGoogleSignInError("Konfigurasi Google tidak ditemukan.");
            return;
        }

        googleSignInInProgress = true;
        try {
            GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build();
            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build();
            CredentialManager manager = CredentialManager.create(this);
            Executor mainExecutor = command -> runOnUiThread(command);
            manager.getCredentialAsync(this, request, new CancellationSignal(), mainExecutor,
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override
                        public void onResult(GetCredentialResponse result) {
                            googleSignInInProgress = false;
                            handleGoogleCredential(result.getCredential());
                        }

                        @Override
                        public void onError(GetCredentialException e) {
                            googleSignInInProgress = false;
                            notifyGoogleSignInError(describeGoogleSignInError(e));
                        }
                    });
        } catch (Exception e) {
            googleSignInInProgress = false;
            notifyGoogleSignInError(e.getMessage() != null ? e.getMessage() : "Login Google gagal.");
        }
    }

    private void handleGoogleCredential(Credential credential) {
        try {
            GoogleIdTokenCredential googleCredential;
            if (credential instanceof GoogleIdTokenCredential) {
                googleCredential = (GoogleIdTokenCredential) credential;
            } else if (GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                googleCredential = GoogleIdTokenCredential.createFrom(credential.getData());
            } else {
                notifyGoogleSignInError("Kredensial Google tidak dikenali.");
                return;
            }
            String idToken = googleCredential.getIdToken();
            if (idToken == null || idToken.isEmpty()) {
                notifyGoogleSignInError("Token Google kosong.");
                return;
            }
            String script = "window.onAltoGoogleSignIn&&window.onAltoGoogleSignIn("
                    + JSONObject.quote(idToken) + ");";
            webView.post(() -> webView.evaluateJavascript(script, null));
        } catch (Exception e) {
            notifyGoogleSignInError(e.getMessage() != null ? e.getMessage() : "Login Google gagal.");
        }
    }

    private String describeGoogleSignInError(GetCredentialException e) {
        if (e instanceof GetCredentialCancellationException) {
            return "Login Google dibatalkan.";
        }
        if (e instanceof NoCredentialException) {
            return "Tidak ada akun Google yang tersedia di perangkat.";
        }
        String message = e.getMessage();
        return message != null && !message.isEmpty() ? message : "Login Google gagal.";
    }

    private void notifyGoogleSignInError(String message) {
        String script = "window.onAltoGoogleSignInError&&window.onAltoGoogleSignInError("
                + JSONObject.quote(message) + ");";
        webView.post(() -> webView.evaluateJavascript(script, null));
    }

    private class AppWebViewClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri != null && APP_HOST.equals(uri.getHost())) {
                String path = uri.getPath();
                if (path == null || "/".equals(path)) {
                    path = "/assets/index.html";
                }
                if (path.startsWith("/assets/")) {
                    String assetPath = path.substring("/assets/".length());
                    try {
                        if ("index.html".equals(assetPath)) {
                            return new WebResourceResponse("text/html", "utf-8", buildIndexResponse());
                        }
                        InputStream stream = getAssets().open(assetPath);
                        return new WebResourceResponse(guessMimeType(assetPath), "utf-8", stream);
                    } catch (IOException e) {
                        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, null);
                    }
                }
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if ("whatsapp".equals(scheme)
                    || ("https".equals(scheme) && host != null
                    && ("wa.me".equals(host) || "api.whatsapp.com".equals(host)
                    || host.endsWith(".whatsapp.com")))) {
                openExternally(uri);
                return true;
            }
            if ("http".equals(scheme) || "https".equals(scheme)) {
                return false;
            }
            openExternally(uri);
            return true;
        }

        @Override
        public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
            Uri uri = Uri.parse(url);
            currentHost = uri.getHost() != null ? uri.getHost() : APP_HOST;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            view.evaluateJavascript(DOWNLOAD_BRIDGE_JS, null);
        }
    }

    private class AppWebChromeClient extends WebChromeClient {
        @Override
        public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("ALTOPRO")
                    .setMessage(message)
                    .setPositiveButton("OK", (dialog, which) -> result.confirm())
                    .setOnCancelListener(dialog -> result.confirm())
                    .show();
            return true;
        }

        @Override
        public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("ALTOPRO")
                    .setMessage(message)
                    .setPositiveButton("Ya", (dialog, which) -> result.confirm())
                    .setNegativeButton("Batal", (dialog, which) -> result.cancel())
                    .setOnCancelListener(dialog -> result.cancel())
                    .show();
            return true;
        }

        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(null);
            }
            filePathCallback = callback;

            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(resolveAcceptType(params));
            if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            }
            try {
                startActivityForResult(Intent.createChooser(intent, getString(R.string.choose_file)),
                        REQUEST_FILE_CHOOSER);
                return true;
            } catch (ActivityNotFoundException e) {
                filePathCallback = null;
                return false;
            }
        }

    }

    private String resolveAcceptType(WebChromeClient.FileChooserParams params) {
        String[] acceptTypes = params.getAcceptTypes();
        if (acceptTypes != null) {
            for (String accept : acceptTypes) {
                if (accept != null && !accept.trim().isEmpty()) {
                    return accept.split(",")[0].trim();
                }
            }
        }
        return "*/*";
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_FILE_CHOOSER) {
            super.onActivityResult(requestCode, resultCode, data);
            return;
        }
        if (filePathCallback == null) {
            return;
        }
        Uri[] results = null;
        if (resultCode == RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                results = new Uri[count];
                for (int i = 0; i < count; i++) {
                    results[i] = data.getClipData().getItemAt(i).getUri();
                }
            } else if (data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
        }
        filePathCallback.onReceiveValue(results);
        filePathCallback = null;
    }

    private class NativeFileBridge {
        @JavascriptInterface
        public void signInWithGoogle() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(MainActivity.this::startGoogleSignIn);
        }

        @JavascriptInterface
        public void openWhatsApp(String url) {
            if (!APP_HOST.equals(currentHost) || url == null) {
                return;
            }
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (!"wa.me".equals(host) && !"api.whatsapp.com".equals(host)) {
                return;
            }
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException e) {
                    toast(getString(R.string.no_app_for_link));
                }
            });
        }

        @JavascriptInterface
        public void openPlayStore() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + getPackageName())));
                } catch (ActivityNotFoundException e) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + getPackageName())));
                    } catch (ActivityNotFoundException ignored) {
                        toast(getString(R.string.no_app_for_link));
                    }
                }
            });
        }

        @JavascriptInterface
        public void saveBase64(String dataUrl, String fileName) {
            if (!APP_HOST.equals(currentHost) || dataUrl == null || !dataUrl.startsWith("data:")) {
                return;
            }
            int comma = dataUrl.indexOf(',');
            if (comma < 0) {
                return;
            }
            String header = dataUrl.substring(5, comma);
            String mimeType = header.split(";")[0];
            if (mimeType.isEmpty()) {
                mimeType = "application/octet-stream";
            }
            final byte[] bytes;
            try {
                bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
            } catch (IllegalArgumentException e) {
                return;
            }
            final String resolvedMime = mimeType;
            runOnUiThread(() -> saveBytes(bytes, fileName, resolvedMime));
        }
    }

    private void handleDownload(String url, String userAgent, String contentDisposition,
                                String mimeType, long contentLength) {
        if (url == null || url.startsWith("data:") || url.startsWith("blob:")) {
            return;
        }
        try {
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setMimeType(mimeType);
            request.addRequestHeader("User-Agent", userAgent);
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager != null) {
                manager.enqueue(request);
                toast(getString(R.string.downloading_file, fileName));
            }
        } catch (Exception e) {
            openExternally(Uri.parse(url));
        }
    }

    private void saveBytes(byte[] bytes, String fileName, String mimeType) {
        String safeName = sanitizeFileName(fileName);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ioExecutor.execute(() -> saveBytesToMediaStore(bytes, safeName, mimeType));
            return;
        }

        if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingBytes = bytes;
            pendingFileName = safeName;
            pendingMimeType = mimeType;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_STORAGE_PERMISSION);
            return;
        }
        ioExecutor.execute(() -> writeToPublicDownloads(bytes, safeName, mimeType));
    }

    private void saveBytesToMediaStore(byte[] bytes, String fileName, String mimeType) {
        Uri uri = null;
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("MediaStore insert failed");
            }
            try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                if (stream == null) {
                    throw new IOException("MediaStore stream unavailable");
                }
                stream.write(bytes);
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(uri, done, null, null);
            toastOnUi(getString(R.string.file_saved, "Downloads/" + fileName));
        } catch (Exception e) {
            if (uri != null) {
                try {
                    getContentResolver().delete(uri, null, null);
                } catch (Exception ignored) {
                }
            }
            saveToAppDirectory(bytes, fileName);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_APP_PERMISSIONS) {
            return;
        }
        if (requestCode != REQUEST_STORAGE_PERMISSION || pendingBytes == null) {
            return;
        }
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            byte[] bytes = pendingBytes;
            String fileName = pendingFileName;
            String mimeType = pendingMimeType;
            ioExecutor.execute(() -> writeToPublicDownloads(bytes, fileName, mimeType));
        } else {
            byte[] bytes = pendingBytes;
            String fileName = pendingFileName;
            ioExecutor.execute(() -> saveToAppDirectory(bytes, fileName));
        }
        pendingBytes = null;
        pendingFileName = null;
        pendingMimeType = null;
    }

    private void writeToPublicDownloads(byte[] bytes, String fileName, String mimeType) {
        File directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File target = uniqueFile(directory, fileName);
        try {
            writeFile(target, bytes);
            android.media.MediaScannerConnection.scanFile(
                    this, new String[]{target.getAbsolutePath()}, new String[]{mimeType}, null);
            toastOnUi(getString(R.string.file_saved, "Downloads/" + target.getName()));
        } catch (IOException e) {
            saveToAppDirectory(bytes, fileName);
        }
    }

    private void saveToAppDirectory(byte[] bytes, String fileName) {
        File directory = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (directory == null) {
            directory = new File(getFilesDir(), "downloads");
        }
        File target = uniqueFile(directory, fileName);
        try {
            writeFile(target, bytes);
            toastOnUi(getString(R.string.file_saved, target.getAbsolutePath()));
        } catch (IOException e) {
            toastOnUi(getString(R.string.file_save_failed));
        }
    }

    private void writeFile(File target, byte[] bytes) throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent);
        }
        try (FileOutputStream stream = new FileOutputStream(target)) {
            stream.write(bytes);
        }
    }

    private File uniqueFile(File directory, String fileName) {
        File target = new File(directory, fileName);
        if (!target.exists()) {
            return target;
        }
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        String extension = dot > 0 ? fileName.substring(dot) : "";
        for (int i = 1; i < 1000; i++) {
            target = new File(directory, base + " (" + i + ")" + extension);
            if (!target.exists()) {
                return target;
            }
        }
        return new File(directory, System.currentTimeMillis() + "_" + fileName);
    }

    private String sanitizeFileName(String fileName) {
        String name = fileName == null ? "" : fileName.trim();
        if (name.isEmpty()) {
            name = "ALTOPRO_" + System.currentTimeMillis();
        }
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private String guessMimeType(String path) {
        String extension = MimeTypeMap.getFileExtensionFromUrl(path);
        if (extension != null) {
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
            if (mime != null) {
                return mime;
            }
        }
        if (path.endsWith(".html") || path.endsWith(".htm")) {
            return "text/html";
        }
        if (path.endsWith(".js")) {
            return "application/javascript";
        }
        if (path.endsWith(".css")) {
            return "text/css";
        }
        if (path.endsWith(".json")) {
            return "application/json";
        }
        return "application/octet-stream";
    }

    private void openExternally(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
            toast(getString(R.string.no_app_for_link));
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void toastOnUi(String message) {
        runOnUiThread(() -> toast(message));
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }
}
