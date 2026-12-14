package io.yash.meetube.tv;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class LoginActivity extends Activity {
    private static final String PREFS = "mytube_login";
    private static final String PANEL_URL = "https://" + "mytubepremiun." + "coswbo.com" + "/panel/api/check_code.php";
    private EditText inputCode;
    private TextView statusText;
    private Button btnConnect;
    private ProgressBar progressBar;
    private boolean loading = false;
    public static boolean isLoggedIn(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String code = p.getString("code", null);
        if (code == null || code.isEmpty()) return false;
        String exp = p.getString("expires_at", "").trim();
        if (exp.isEmpty()) return true;
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(exp.length() <= 10 ? exp + " 23:59:59" : exp);
            return d == null || System.currentTimeMillis() < d.getTime();
        } catch (Exception e) { return true; }
    }
    public static String getDeviceId(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = p.getString("device_id", null);
        if (id == null || id.isEmpty()) { id = UUID.randomUUID().toString(); p.edit().putString("device_id", id).apply(); }
        return id;
    }
    private int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }
    private static class TubeLogoView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path playPath = new Path();
        public TubeLogoView(Context context) { super(context); }
        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            paint.setColor(Color.WHITE); rect.set(0, 0, w, h); canvas.drawRoundRect(rect, w * 0.25f, h * 0.25f, paint);
            paint.setColor(Color.parseColor("#FF0000")); rect.set(w * 0.13f, h * 0.23f, w * 0.87f, h * 0.77f); canvas.drawRoundRect(rect, w * 0.22f, h * 0.22f, paint);
            paint.setColor(Color.WHITE); playPath.reset(); float cx = w * 0.52f, cy = h * 0.50f, s = w * 0.13f;
            playPath.moveTo(cx - s * 0.7f, cy - s); playPath.lineTo(cx + s * 1.1f, cy); playPath.lineTo(cx - s * 0.7f, cy + s); playPath.close();
            canvas.drawPath(playPath, paint);
        }
    }
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.BLACK); getWindow().setNavigationBarColor(Color.BLACK);
        LinearLayout center = new LinearLayout(this); center.setOrientation(LinearLayout.VERTICAL); center.setGravity(Gravity.CENTER); center.setBackgroundColor(Color.BLACK); center.setPadding(dp(24), dp(20), dp(24), dp(20));
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER_HORIZONTAL); card.setPadding(dp(28), dp(28), dp(28), dp(28));
        GradientDrawable cardBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.parseColor("#1F1414"), Color.parseColor("#141414")});
        cardBg.setCornerRadius(dp(26)); cardBg.setStroke(dp(2), Color.parseColor("#8B1A1A")); card.setBackground(cardBg);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(76), dp(76)); logoLp.bottomMargin = dp(16); card.addView(new TubeLogoView(this), logoLp);
        TextView title = new TextView(this); title.setText("YouTube TV Access"); title.setTextColor(Color.WHITE); title.setTextSize(23); title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-2, -2); tLp.bottomMargin = dp(6); card.addView(title, tLp);
        TextView sub = new TextView(this); sub.setText("Enter your code"); sub.setTextColor(Color.parseColor("#B0B0B0")); sub.setTextSize(15); sub.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-2, -2); sLp.bottomMargin = dp(20); card.addView(sub, sLp);
        inputCode = new EditText(this); inputCode.setHint("Ex: 123456"); inputCode.setHintTextColor(Color.parseColor("#888888")); inputCode.setTextColor(Color.parseColor("#111111")); inputCode.setTextSize(18); inputCode.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); inputCode.setGravity(Gravity.CENTER); inputCode.setSingleLine(true);
        inputCode.setFocusable(true); inputCode.setFocusableInTouchMode(true);
        inputCode.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); inputCode.setImeOptions(EditorInfo.IME_ACTION_DONE); inputCode.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        inputCode.setPadding(dp(18), dp(14), dp(18), dp(14)); GradientDrawable inBg = new GradientDrawable(); inBg.setColor(Color.WHITE); inBg.setCornerRadius(dp(16)); inputCode.setBackground(inBg);
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(-1, -2); inLp.bottomMargin = dp(14); card.addView(inputCode, inLp);
        statusText = new TextView(this); statusText.setTextSize(14); statusText.setTypeface(Typeface.MONOSPACE); statusText.setGravity(Gravity.CENTER); statusText.setVisibility(View.GONE);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(-1, -2); stLp.bottomMargin = dp(12); card.addView(statusText, stLp);
        progressBar = new ProgressBar(this); progressBar.setVisibility(View.GONE); LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(30), dp(30)); pbLp.bottomMargin = dp(12); card.addView(progressBar, pbLp);
        btnConnect = new Button(this); btnConnect.setText("CONNECT"); btnConnect.setTextColor(Color.WHITE); btnConnect.setTextSize(17); btnConnect.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); btnConnect.setFocusable(true);
        StateListDrawable btnStates = new StateListDrawable();
        GradientDrawable btnFocus = new GradientDrawable(); btnFocus.setColor(Color.parseColor("#FF3333")); btnFocus.setCornerRadius(dp(28)); btnFocus.setStroke(dp(3), Color.WHITE);
        GradientDrawable btnNorm = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Color.parseColor("#FF1A1A"), Color.parseColor("#CC0000")}); btnNorm.setCornerRadius(dp(28));
        btnStates.addState(new int[]{android.R.attr.state_focused}, btnFocus); btnStates.addState(new int[]{}, btnNorm); btnConnect.setBackground(btnStates);
        card.addView(btnConnect, new LinearLayout.LayoutParams(-1, dp(52)));
        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels - dp(48), dp(420));
        center.addView(card, new LinearLayout.LayoutParams(maxW, -2)); FrameLayout root = new FrameLayout(this); root.setBackgroundColor(Color.BLACK); root.addView(center, new FrameLayout.LayoutParams(-1, -1)); setContentView(root);
        btnConnect.setOnClickListener(v -> connect()); inputCode.setOnEditorActionListener((v, id, ev) -> { connect(); return true; });
    }
    private void connect() {
        final String code = inputCode.getText().toString().trim(); if (code.isEmpty() || loading) return;
        loading = true; btnConnect.setEnabled(false); progressBar.setVisibility(View.VISIBLE); statusText.setVisibility(View.GONE);
        final String devId = getDeviceId(this); final String devName = "TV " + (Build.MODEL != null ? Build.MODEL : "AndroidTV");
        new Thread(() -> {
            String err = null, ok = null, exp = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(PANEL_URL).openConnection(); c.setRequestMethod("POST"); c.setConnectTimeout(10000); c.setReadTimeout(10000); c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                String p = "code=" + URLEncoder.encode(code, "UTF-8") + "&device_id=" + URLEncoder.encode(devId, "UTF-8") + "&device_name=" + URLEncoder.encode(devName, "UTF-8");
                try (OutputStream os = c.getOutputStream()) { os.write(p.getBytes("UTF-8")); }
                InputStream is = c.getResponseCode() < 300 ? c.getInputStream() : c.getErrorStream(); StringBuilder sb = new StringBuilder();
                if (is != null) try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) { String l; while ((l = br.readLine()) != null) sb.append(l); }
                c.disconnect(); JSONObject j = new JSONObject(sb.toString());
                if (j.optBoolean("ok", false)) { exp = j.optString("expires_at", j.optString("fecha_vencimiento", j.optString("expira", ""))); ok = !exp.isEmpty() ? "Vence: " + exp : "Acceso activo"; }
                else { String r = j.optString("reason", ""); if ("expired".equals(r)) err = "Codigo vencido"; else if ("blocked".equals(r)) err = "Codigo bloqueado"; else if ("device_limit".equals(r)) err = "Limite de dispositivos alcanzado"; else if ("not_found".equals(r) || "missing_code".equals(r)) err = "Codigo invalido"; else err = "Error de conexion"; }
            } catch (Exception e) { err = "Error de conexion"; }
            final String fErr = err, fOk = ok, fExp = exp;
            new Handler(Looper.getMainLooper()).post(() -> {
                loading = false; btnConnect.setEnabled(true); progressBar.setVisibility(View.GONE);
                if (fOk != null) { getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("code", code).putString("expires_at", fExp).apply(); statusText.setTextColor(Color.parseColor("#4CAF5C")); statusText.setText(fOk); statusText.setVisibility(View.VISIBLE); Toast.makeText(this, fOk, Toast.LENGTH_LONG).show(); new Handler(Looper.getMainLooper()).postDelayed(() -> { finish(); }, 1200); }
                else { statusText.setTextColor(Color.parseColor("#FF5252")); statusText.setText(fErr); statusText.setVisibility(View.VISIBLE); }
            });
        }).start();
    }
    @Override public void onBackPressed() { finishAffinity(); }
    public static void verifyRemote(final Activity act) {
        final SharedPreferences p = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final String code = p.getString("code", null);
        if (code == null || code.isEmpty()) return;
        final String devId = getDeviceId(act);
        final String devName = "TV " + (Build.MODEL != null ? Build.MODEL : "AndroidTV");
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(PANEL_URL).openConnection();
                c.setRequestMethod("POST"); c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                String q = "code=" + URLEncoder.encode(code, "UTF-8") + "&device_id=" + URLEncoder.encode(devId, "UTF-8") + "&device_name=" + URLEncoder.encode(devName, "UTF-8");
                try (OutputStream os = c.getOutputStream()) { os.write(q.getBytes("UTF-8")); }
                InputStream is = c.getResponseCode() < 300 ? c.getInputStream() : c.getErrorStream();
                StringBuilder sb = new StringBuilder();
                if (is != null) try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) { String l; while ((l = br.readLine()) != null) sb.append(l); }
                c.disconnect(); JSONObject j = new JSONObject(sb.toString());
                if (!j.optBoolean("ok", false)) {
                    String r = j.optString("reason", "");
                    if ("blocked".equals(r) || "expired".equals(r) || "not_found".equals(r) || "device_limit".equals(r)) {
                        p.edit().remove("code").remove("expires_at").apply();
                        new Handler(Looper.getMainLooper()).post(() -> {
                            Toast.makeText(act, "blocked".equals(r) ? "Codigo bloqueado" : "Codigo vencido", Toast.LENGTH_LONG).show();
                            act.startActivity(new Intent(act, LoginActivity.class));
                        });
                    }
                } else {
                    String exp = j.optString("expires_at", j.optString("fecha_vencimiento", ""));
                    if (!exp.isEmpty()) p.edit().putString("expires_at", exp).apply();
                }
            } catch (Exception ignored) {}
        }).start();
    }
}
