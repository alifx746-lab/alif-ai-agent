package com.alif.aiagent;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION = 41;
    private WebView webView;
    private String appHost;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Uri startUri = Uri.parse(BuildConfig.BACKEND_URL);
        appHost = startUri.getHost();
        webView = new WebView(this);
        setContentView(webView);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("bn", "BD"));
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) settings.setSafeBrowsingEnabled(true);

        webView.addJavascriptInterface(new AgentBridge(), "AlifAndroid");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if (("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                        && appHost != null && appHost.equalsIgnoreCase(uri.getHost())) return false;
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    return true;
                }
                return true;
            }
        });
        webView.loadUrl(BuildConfig.BACKEND_URL);
    }

    private void sendToPage(String method, String value) {
        if (webView == null) return;
        String safe = org.json.JSONObject.quote(value == null ? "" : value);
        runOnUiThread(() -> webView.evaluateJavascript("window.AlifVoice && window.AlifVoice." + method + "(" + safe + ")", null));
    }

    private void beginRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sendToPage("onError", "এই ডিভাইসে Speech Recognition পাওয়া যায়নি।");
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle params) { sendToPage("onStatus", "শুনছি…"); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float rmsdB) {}
            public void onBufferReceived(byte[] buffer) {}
            public void onEndOfSpeech() { sendToPage("onStatus", "কথা বুঝে নিচ্ছি…"); }
            public void onError(int error) { sendToPage("onError", "ভয়েস শনাক্ত করা যায়নি। আবার চেষ্টা করো।"); }
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) sendToPage("onResult", matches.get(0));
                else sendToPage("onError", "কথা শনাক্ত করা যায়নি।");
            }
            public void onPartialResults(Bundle partialResults) {}
            public void onEvent(int eventType, Bundle params) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        recognizer.startListening(intent);
    }

    private class AgentBridge {
        @JavascriptInterface public void requestVoice() {
            runOnUiThread(() -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION);
                } else beginRecognition();
            });
        }
        @JavascriptInterface public void speak(String text) {
            runOnUiThread(() -> {
                if (ttsReady && text != null && !text.trim().isEmpty())
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alif-answer");
            });
        }
        @JavascriptInterface public void stopSpeaking() {
            runOnUiThread(() -> { if (tts != null) tts.stop(); });
        }
        @JavascriptInterface public void openApp(String app) {
            runOnUiThread(() -> {
                Map<String, String> packages = new HashMap<>();
                packages.put("youtube", "com.google.android.youtube");
                packages.put("facebook", "com.facebook.katana");
                packages.put("whatsapp", "com.whatsapp");
                packages.put("instagram", "com.instagram.android");
                packages.put("tiktok", "com.zhiliaoapp.musically");
                packages.put("gmail", "com.google.android.gm");
                packages.put("chrome", "com.android.chrome");
                String pkg = packages.get(app == null ? "" : app.toLowerCase(Locale.ROOT));
                if (pkg == null) { sendToPage("onActionResult", "এই অ্যাপটি অনুমোদিত তালিকায় নেই।"); return; }
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch == null) sendToPage("onActionResult", "অ্যাপটি ইনস্টল করা নেই বা খোলা যাচ্ছে না।");
                else { launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(launch); sendToPage("onActionResult", app + " খোলার অনুরোধ পাঠানো হয়েছে।"); }
            });
        }
        @JavascriptInterface public void openWebsite(String url) {
            runOnUiThread(() -> {
                try {
                    Uri uri = Uri.parse(url);
                    if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) throw new IllegalArgumentException();
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    sendToPage("onActionResult", "ব্রাউজারে ওয়েবসাইট খোলা হচ্ছে।");
                } catch (Exception e) { sendToPage("onActionResult", "নিরাপদ HTTPS ওয়েবসাইটের ঠিকানা পাওয়া যায়নি।"); }
            });
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) beginRecognition();
            else sendToPage("onError", "ভয়েস ব্যবহারের জন্য Microphone permission প্রয়োজন।");
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
        if (webView != null) { webView.destroy(); webView = null; }
        super.onDestroy();
    }
}