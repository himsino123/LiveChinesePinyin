package com.sino.livepinyin;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private TextView statusText, chineseText, pinyinText;
    private SpeechRecognizer speechRecognizer;
    private Intent speechIntent;
    private boolean isListening = false;
    private final Handler handler = new Handler();
    private static final int REQ_AUDIO = 10;
    private static final Map<Character, String> PY = new HashMap<>();

    static {
        String[][] data = {
                {"你","nǐ"},{"好","hǎo"},{"吗","ma"},{"我","wǒ"},{"是","shì"},{"不","bù"},{"很","hěn"},{"高","gāo"},{"兴","xìng"},{"认","rèn"},{"识","shí"},
                {"想","xiǎng"},{"喝","hē"},{"水","shuǐ"},{"吃","chī"},{"饭","fàn"},{"在","zài"},{"哪","nǎ"},{"里","lǐ"},{"这","zhè"},{"那","nà"},
                {"他","tā"},{"她","tā"},{"们","men"},{"的","de"},{"了","le"},{"有","yǒu"},{"没","méi"},{"什","shén"},{"么","me"},{"谁","shéi"},
                {"多","duō"},{"少","shǎo"},{"钱","qián"},{"今","jīn"},{"天","tiān"},{"明","míng"},{"昨","zuó"},{"现","xiàn"},{"点","diǎn"},{"分","fēn"},
                {"中","zhōng"},{"国","guó"},{"文","wén"},{"汉","hàn"},{"语","yǔ"},{"英","yīng"},{"柬","jiǎn"},{"埔","pǔ"},{"寨","zhài"},{"日","rì"},
                {"本","běn"},{"人","rén"},{"老","lǎo"},{"师","shī"},{"学","xué"},{"生","shēng"},{"习","xí"},{"说","shuō"},{"听","tīng"},{"看","kàn"},
                {"写","xiě"},{"读","dú"},{"会","huì"},{"能","néng"},{"可","kě"},{"以","yǐ"},{"请","qǐng"},{"谢","xiè"},{"对","duì"},{"起","qǐ"},
                {"再","zài"},{"见","jiàn"},{"爱","ài"},{"欢","huān"},{"喜","xǐ"},{"要","yào"},{"买","mǎi"},{"卖","mài"},{"去","qù"},{"来","lái"},
                {"走","zǒu"},{"坐","zuò"},{"车","chē"},{"机","jī"},{"场","chǎng"},{"酒","jiǔ"},{"店","diàn"},{"电","diàn"},{"话","huà"},{"号","hào"},
                {"朋","péng"},{"友","yǒu"},{"家","jiā"},{"工","gōng"},{"作","zuò"},{"忙","máng"},{"累","lèi"},{"快","kuài"},{"慢","màn"},{"大","dà"},
                {"小","xiǎo"},{"热","rè"},{"冷","lěng"},{"新","xīn"},{"旧","jiù"},{"红","hóng"},{"白","bái"},{"黑","hēi"},{"蓝","lán"},{"绿","lǜ"},
                {"一","yī"},{"二","èr"},{"三","sān"},{"四","sì"},{"五","wǔ"},{"六","liù"},{"七","qī"},{"八","bā"},{"九","jiǔ"},{"十","shí"},
                {"百","bǎi"},{"千","qiān"},{"万","wàn"},{"零","líng"},{"上","shàng"},{"下","xià"},{"左","zuǒ"},{"右","yòu"},{"前","qián"},{"后","hòu"},
                {"开","kāi"},{"关","guān"},{"门","mén"},{"网","wǎng"},{"络","luò"},{"手","shǒu"},{"脑","nǎo"},{"电","diàn"},{"影","yǐng"},{"音","yīn"},
                {"乐","yuè"},{"名","míng"},{"字","zì"},{"叫","jiào"},{"怎","zěn"},{"样","yàng"},{"为","wèi"},{"什","shén"},{"因","yīn"},{"为","wèi"}
        };
        for (String[] item : data) PY.put(item[0].charAt(0), item[1]);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(getResources().getIdentifier("activity_main", "layout", getPackageName()));
        statusText = findViewById(getResources().getIdentifier("statusText", "id", getPackageName()));
        chineseText = findViewById(getResources().getIdentifier("chineseText", "id", getPackageName()));
        pinyinText = findViewById(getResources().getIdentifier("pinyinText", "id", getPackageName()));
        Button startButton = findViewById(getResources().getIdentifier("startButton", "id", getPackageName()));
        Button stopButton = findViewById(getResources().getIdentifier("stopButton", "id", getPackageName()));

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
        }
        setupSpeech();
        startButton.setOnClickListener(v -> startListening());
        stopButton.setOnClickListener(v -> stopListening());
    }

    private void setupSpeech() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText("Speech recognition not available. Install/update Google app.");
            return;
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN");
        speechIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { statusText.setText("Listening Chinese..."); }
            @Override public void onBeginningOfSpeech() { statusText.setText("Voice detected..."); }
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { statusText.setText("Processing..."); }
            @Override public void onError(int error) { if (isListening) restart(); else statusText.setText("Stopped"); }
            @Override public void onResults(Bundle results) { handle(results); if (isListening) restart(); }
            @Override public void onPartialResults(Bundle partialResults) { handle(partialResults); }
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void handle(Bundle results) {
        ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty()) {
            String chinese = list.get(0);
            chineseText.setText(chinese);
            pinyinText.setText(toPinyin(chinese));
        }
    }

    private void startListening() {
        if (speechRecognizer == null) return;
        isListening = true;
        statusText.setText("Starting...");
        speechRecognizer.startListening(speechIntent);
    }

    private void stopListening() {
        isListening = false;
        if (speechRecognizer != null) speechRecognizer.stopListening();
        statusText.setText("Stopped");
    }

    private void restart() {
        handler.postDelayed(() -> {
            try {
                speechRecognizer.cancel();
                speechRecognizer.startListening(speechIntent);
            } catch (Exception ignored) {}
        }, 350);
    }

    private String toPinyin(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String p = PY.get(c);
            if (p != null) out.append(p).append(' ');
            else out.append(c);
        }
        return out.toString().trim();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) speechRecognizer.destroy();
    }
}
