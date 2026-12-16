package com.altomedia.cineprompt;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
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
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import androidx.annotation.RequiresApi;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import org.json.JSONObject;

public class MainActivity extends Activity {

    private static final String APP_HOST = "appassets.androidplatform.net";
    private static final String START_URL = "https://" + APP_HOST + "/assets/index.html";
    private static final String APP_VERSION = "1.1.5";

    private static final int REQUEST_FILE_CHOOSER = 1001;
    private static final int REQUEST_STORAGE_PERMISSION = 1002;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1003;
    private static final String PERMISSION_PREFS = "altopro_permissions";
    private static final String PREF_NOTIFICATION_REQUESTED = "notification_requested";

    private static final String BANNER_AD_UNIT_ID = BuildConfig.DEBUG
            ? "ca-app-pub-3940256099942544/6300978111"
            : "ca-app-pub-6881903056221433/3641417320";
    private static final String REWARDED_AD_UNIT_ID = BuildConfig.DEBUG
            ? "ca-app-pub-3940256099942544/5224354917"
            : "ca-app-pub-6881903056221433/2913165729";
    private static final long REWARD_LOAD_TIMEOUT_MS = 3500L;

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
    private LinearLayout rootLayout;
    private AdView bannerAdView;
    private ValueCallback<Uri[]> filePathCallback;
    private String currentHost = APP_HOST;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private RewardedAd rewardedAd;
    private boolean rewardedAdLoading;
    private String pendingRewardRequestId;
    private final Runnable rewardLoadTimeout = () -> {
        if (pendingRewardRequestId == null) {
            return;
        }
        if (rewardedAd != null) {
            showRewardedAdInternal();
        } else {
            finishReward("unavailable");
        }
    };

    private byte[] pendingBytes;
    private String pendingFileName;
    private String pendingMimeType;
    private boolean googleSignInInProgress;
    private boolean notificationPermissionRequestInFlight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFF09090B);
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(0xFF09090B);
        rootLayout.addView(webView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(rootLayout);
        applySystemBarInsets();
        configureWebView();
        setupAds();
        GenerationService.ensureChannels(this);
        rootLayout.postDelayed(this::requestNotificationPermissionIfNeeded, 500);

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(START_URL);
        }
    }

    private int getStatusBarFallbackHeight() {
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

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || notificationPermissionRequestInFlight
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PERMISSION_PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean(PREF_NOTIFICATION_REQUESTED, false)) {
            prefs.edit().putBoolean(PREF_NOTIFICATION_REQUESTED, true).apply();
            requestNotificationPermission();
            return;
        }
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.notification_permission_title)
                    .setMessage(R.string.notification_permission_message)
                    .setPositiveButton(R.string.notification_permission_allow,
                            (dialog, which) -> requestNotificationPermission())
                    .setNegativeButton(R.string.notification_permission_later, null)
                    .show();
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || notificationPermissionRequestInFlight) {
            return;
        }
        notificationPermissionRequestInFlight = true;
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQUEST_NOTIFICATION_PERMISSION);
    }

    private void requestOrOpenNotificationSettings() {
        if (notificationPermissionRequestInFlight) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            SharedPreferences prefs = getSharedPreferences(PERMISSION_PREFS, MODE_PRIVATE);
            boolean asked = prefs.getBoolean(PREF_NOTIFICATION_REQUESTED, false);
            if (!asked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                if (!asked) {
                    prefs.edit().putBoolean(PREF_NOTIFICATION_REQUESTED, true).apply();
                }
                requestNotificationPermission();
                return;
            }
        }
        openNotificationSettings();
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException firstError) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (ActivityNotFoundException ignored) {
                toast(getString(R.string.notification_settings_unavailable));
            }
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return true;
        }
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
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

    private void setupAds() {
        MobileAds.initialize(this, initializationStatus -> runOnUiThread(() -> {
            loadBannerAd();
            loadRewardedAd();
        }));
    }

    private void loadBannerAd() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (bannerAdView == null) {
            bannerAdView = new AdView(this);
            bannerAdView.setAdUnitId(BANNER_AD_UNIT_ID);
            bannerAdView.setAdSize(AdSize.BANNER);
            bannerAdView.setVisibility(View.GONE);
            bannerAdView.setAdListener(new AdListener() {
                @Override
                public void onAdLoaded() {
                    if (bannerAdView != null) {
                        bannerAdView.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onAdFailedToLoad(LoadAdError adError) {
                    if (bannerAdView != null) {
                        bannerAdView.setVisibility(View.GONE);
                    }
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.gravity = Gravity.CENTER_HORIZONTAL;
            rootLayout.addView(bannerAdView, params);
        }
        try {
            bannerAdView.loadAd(new AdRequest.Builder().build());
        } catch (Exception e) {
            bannerAdView.setVisibility(View.GONE);
        }
    }

    private void loadRewardedAd() {
        if (rewardedAd != null || rewardedAdLoading || isFinishing() || isDestroyed()) {
            return;
        }
        rewardedAdLoading = true;
        try {
            RewardedAd.load(this, REWARDED_AD_UNIT_ID, new AdRequest.Builder().build(),
                    new RewardedAdLoadCallback() {
                        @Override
                        public void onAdLoaded(RewardedAd ad) {
                            rewardedAdLoading = false;
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            rewardedAd = ad;
                            if (pendingRewardRequestId != null) {
                                mainHandler.removeCallbacks(rewardLoadTimeout);
                                showRewardedAdInternal();
                            }
                        }

                        @Override
                        public void onAdFailedToLoad(LoadAdError adError) {
                            rewardedAdLoading = false;
                            if (pendingRewardRequestId != null) {
                                finishReward("unavailable");
                            }
                        }
                    });
        } catch (Exception e) {
            rewardedAdLoading = false;
            if (pendingRewardRequestId != null) {
                finishReward("unavailable");
            }
        }
    }

    private void requestRewardedAd(String requestId) {
        if (requestId == null || requestId.isEmpty() || isFinishing() || isDestroyed()) {
            return;
        }
        if (pendingRewardRequestId != null) {
            notifyReward(requestId, "busy");
            return;
        }
        pendingRewardRequestId = requestId;
        if (rewardedAd != null) {
            showRewardedAdInternal();
            return;
        }
        if (!rewardedAdLoading) {
            loadRewardedAd();
        }
        mainHandler.removeCallbacks(rewardLoadTimeout);
        mainHandler.postDelayed(rewardLoadTimeout, REWARD_LOAD_TIMEOUT_MS);
    }

    private void showRewardedAdInternal() {
        final String requestId = pendingRewardRequestId;
        final RewardedAd ad = rewardedAd;
        pendingRewardRequestId = null;
        mainHandler.removeCallbacks(rewardLoadTimeout);
        if (requestId == null || ad == null) {
            if (requestId != null) {
                notifyReward(requestId, "unavailable");
            }
            return;
        }
        rewardedAd = null;
        final boolean[] completed = {false};
        final boolean[] earned = {false};
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdShowedFullScreenContent() {
                notifyReward(requestId, "shown");
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                complete(earned[0] ? "rewarded" : "dismissed");
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError adError) {
                complete("failed");
            }

            private void complete(String status) {
                if (completed[0]) {
                    return;
                }
                completed[0] = true;
                notifyReward(requestId, status);
                loadRewardedAd();
            }
        });
        try {
            ad.show(this, rewardItem -> earned[0] = true);
        } catch (Exception e) {
            if (!completed[0]) {
                completed[0] = true;
                notifyReward(requestId, "failed");
                loadRewardedAd();
            }
        }
    }

    private void finishReward(String status) {
        String requestId = pendingRewardRequestId;
        pendingRewardRequestId = null;
        mainHandler.removeCallbacks(rewardLoadTimeout);
        if (requestId != null) {
            notifyReward(requestId, status);
        }
    }

    private void notifyReward(String requestId, String status) {
        if (webView == null || requestId == null) {
            return;
        }
        String script = "window.onAltoRewardAdResult&&window.onAltoRewardAdResult("
                + JSONObject.quote(requestId) + "," + JSONObject.quote(status) + ");";
        webView.post(() -> {
            try {
                webView.evaluateJavascript(script, null);
            } catch (Exception ignored) {
            }
        });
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
                    if (assetPath.contains("..") || assetPath.startsWith("/")) {
                        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, null);
                    }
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
                if (APP_HOST.equals(host)) {
                    return false;
                }
                openExternally(uri);
                return true;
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
        public void showRewardedAd(String requestId) {
            if (!APP_HOST.equals(currentHost) || requestId == null) {
                return;
            }
            runOnUiThread(() -> requestRewardedAd(requestId));
        }

        @JavascriptInterface
        public void openNotificationSettings() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(MainActivity.this::openNotificationSettings);
        }

        @JavascriptInterface
        public void requestOrOpenNotificationSettings() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(MainActivity.this::requestOrOpenNotificationSettings);
        }

        @JavascriptInterface
        public String getNotificationPermissionStatus() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return "not_required";
            }
            return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED ? "granted" : "denied";
        }

        @JavascriptInterface
        public boolean isNetworkAvailable() {
            return MainActivity.this.isNetworkAvailable();
        }

        @JavascriptInterface
        public void playNotificationSound() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> {
                try {
                    final ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 55);
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, 130);
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        try {
                            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 130);
                        } catch (RuntimeException ignored) {
                        }
                    }, 190);
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        try {
                            tone.release();
                        } catch (RuntimeException ignored) {
                        }
                    }, 800);
                } catch (RuntimeException ignored) {
                }
            });
        }

        @JavascriptInterface
        public void startBackgroundGeneration(String label) {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> {
                requestNotificationPermissionIfNeeded();
                if (webView != null) {
                    webView.onResume();
                }
                try {
                    GenerationService.start(MainActivity.this, label);
                } catch (RuntimeException e) {
                    toast("Tidak bisa memulai proses latar belakang.");
                }
            });
        }

        @JavascriptInterface
        public void updateBackgroundGeneration(String label) {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> {
                try {
                    GenerationService.update(MainActivity.this, label);
                } catch (RuntimeException ignored) {
                }
            });
        }

        @JavascriptInterface
        public void finishBackgroundGeneration(boolean success, String message) {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> GenerationService.finish(MainActivity.this, success, message));
        }

        @JavascriptInterface
        public void stopBackgroundGeneration() {
            if (!APP_HOST.equals(currentHost)) {
                return;
            }
            runOnUiThread(() -> GenerationService.cancel(MainActivity.this));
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

    @RequiresApi(Build.VERSION_CODES.Q)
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
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            notificationPermissionRequestInFlight = false;
            if (grantResults.length == 0
                    || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                toast(getString(R.string.notification_permission_denied));
            }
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
        if (GenerationService.isRunning()) {
            moveTaskToBack(true);
            return;
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        if (bannerAdView != null) {
            bannerAdView.pause();
        }
        // Do not pause the WebView while generation is running; pausing it can
        // suspend JS timers and network callbacks that keep the task alive.
        if (webView != null && !GenerationService.isRunning()) {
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
        if (bannerAdView != null) {
            bannerAdView.resume();
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (bannerAdView != null) {
            bannerAdView.destroy();
            bannerAdView = null;
        }
        rewardedAd = null;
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
