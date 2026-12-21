package kr.danmuji.seatmini;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * 지도 위에 떠 있는 버튼. 차량 제어는 전부 HMG-API 명령으로 하고,
 * 상태도 HMG-API 읽기로 가져옵니다. 로그를 뒤지지 않습니다.
 *
 * 위치는 «앞에 떠 있는 화면» 마다 따로 기억합니다. 순정 내비에서 잡아 둔 자리와
 * 카플레이에서 잡아 둔 자리가 다를 수 있어서, 화면이 바뀌면 스스로 옮겨 갑니다.
 */
public class OverlayService extends Service {

    public static final String ACTION_REFRESH = "kr.danmuji.seatmini.REFRESH";

    private static final int POLL_MS   = 2500;   // 차량 상태 다시 읽기
    private static final int SCREEN_MS = 1200;   // 앞 화면 확인
    private static final int MARGIN_DP = 12;

    private WindowManager wm;
    private Prefs prefs;
    private Theme theme;
    private SeatButton.Dim dim;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private HandlerThread workerThread;
    private Handler bg;

    private ViewGroup leftPanel, rightPanel;
    private SeatButton driverHeat, driverVent, passHeat, passVent, wheelBtn;
    private TextView diagView;

    private String screen = Prefs.S_NAV;
    private String lastPkg = "";
    private float density = 3f;

    // ── 수명 ────────────────────────────────────────────────────────────────

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        prefs = new Prefs(this);
        density = getResources().getDisplayMetrics().density;
        workerThread = new HandlerThread("seatmini");
        workerThread.start();
        bg = new Handler(workerThread.getLooper());
        build();
        ui.post(pollTask);
        ui.post(screenTask);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            ui.post(new Runnable() { public void run() { build(); } });
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        teardown();
        if (workerThread != null) workerThread.quit();
        super.onDestroy();
    }

    // ── 만들기 ──────────────────────────────────────────────────────────────

    private int dp(float v) { return Math.round(v * density); }

    private void teardown() {
        if (leftPanel  != null) { try { wm.removeView(leftPanel);  } catch (Exception ignored) {} leftPanel = null; }
        if (rightPanel != null) { try { wm.removeView(rightPanel); } catch (Exception ignored) {} rightPanel = null; }
        driverHeat = driverVent = passHeat = passVent = wheelBtn = null;
        diagView = null;
    }

    /** 설정대로 패널을 다시 만듭니다. 설정 화면에서 바꾸면 여기로 돌아옵니다. */
    private void build() {
        teardown();
        if (!prefs.enabled()) return;

        theme = isNight() ? Theme.night(prefs.theme()) : Theme.of(prefs.theme());
        dim   = SeatButton.Dim.of(prefs.size());

        boolean labels = prefs.showLabels();
        boolean pass   = prefs.showPassenger();
        boolean wheel  = prefs.showWheel();
        boolean heatTop = prefs.heatFirst();

        driverHeat = make(SeatButton.FN_HEAT, getString(R.string.seat_driver), getString(R.string.fn_heat), false);
        driverVent = make(SeatButton.FN_VENT, getString(R.string.seat_driver), getString(R.string.fn_vent), false);
        if (pass) {
            passHeat = make(SeatButton.FN_HEAT, getString(R.string.seat_passenger), getString(R.string.fn_heat), false);
            passVent = make(SeatButton.FN_VENT, getString(R.string.seat_passenger), getString(R.string.fn_vent), false);
        }
        boolean split = Prefs.L_SPLIT.equals(prefs.layout());
        if (wheel) wheelBtn = split
                ? make(SeatButton.FN_WHEEL, getString(R.string.fn_wheel_short), "", false)
                : make(SeatButton.FN_WHEEL, getString(R.string.fn_wheel), "", true);

        if (split) {
            LinearLayout left = panel();
            addOrdered(left, driverHeat, driverVent, heatTop);
            if (wheelBtn != null) add(left, wheelBtn);
            if (prefs.diagnostic()) add(left, diag());
            leftPanel = left;
            attach(left, Gravity.LEFT | Gravity.CENTER_VERTICAL, "L");

            if (pass) {
                LinearLayout right = panel();
                addOrdered(right, passHeat, passVent, heatTop);
                rightPanel = right;
                attach(right, Gravity.RIGHT | Gravity.CENTER_VERTICAL, "R");
            }
        } else {
            LinearLayout one = panel();
            LinearLayout row1 = row(), row2 = row();
            addOrdered(row1, driverHeat, driverVent, heatTop);
            if (pass) addOrdered(row2, passHeat, passVent, heatTop);
            add(one, row1);
            if (pass) add(one, row2);
            if (wheelBtn != null) add(one, wheelBtn);
            if (prefs.diagnostic()) add(one, diag());
            leftPanel = one;
            attach(one, gravityOf(prefs.layout()), "U");
        }
        applyOffsets();
    }

    private SeatButton make(final int fn, String seat, String name, boolean wide) {
        final SeatButton b = new SeatButton(this).setup(fn, seat, name, wide);
        b.apply(theme, dim, prefs.showLabels());
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { press(b); }
        });
        return b;
    }

    private DragPanel panel() {
        DragPanel l = new DragPanel(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = dp(7);
        l.setPadding(p, p, p, p);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(theme.panel);
        bgd.setCornerRadius(dp(theme.radiusDp + 4));
        if (theme.panelBorder != 0) bgd.setStroke(dp(1), theme.panelBorder);
        l.setBackgroundDrawable(bgd);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private void add(ViewGroup parent, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int g = dp(3);
        lp.setMargins(g, g, g, g);
        parent.addView(v, lp);
    }

    private void addOrdered(ViewGroup parent, View heat, View vent, boolean heatTop) {
        if (heatTop) { add(parent, heat); add(parent, vent); }
        else         { add(parent, vent); add(parent, heat); }
    }

    private TextView diag() {
        TextView t = new TextView(this);
        t.setTextColor(0xFF9FD9FF);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        t.setText("읽는 중…");
        diagView = t;
        return t;
    }

    private int gravityOf(String layout) {
        if (Prefs.L_BR.equals(layout)) return Gravity.RIGHT | Gravity.BOTTOM;
        if (Prefs.L_BC.equals(layout)) return Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        return Gravity.LEFT | Gravity.BOTTOM;
    }

    // ── 창 붙이기 · 위치 ────────────────────────────────────────────────────

    private void attach(final ViewGroup v, int gravity, final String group) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.gravity = gravity;
        v.setTag(group);
        try {
            wm.addView(v, lp);
        } catch (Exception e) {
            // 오버레이 권한이 없으면 여기로 옵니다. 설정 화면이 안내합니다.
            return;
        }
        if (v instanceof DragPanel) hookDrag((DragPanel) v, group);
    }

    /** targetSdk 19 로 빌드해서 상수를 직접 씁니다 (TYPE_APPLICATION_OVERLAY = 2038). */
    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_PHONE;
    }

    /**
     * 끌어서 옮기면 지금 보고 있는 화면의 위치로만 저장됩니다.
     * 순정 내비에서 옮긴 자리는 카플레이 자리에 영향을 주지 않습니다.
     */
    private void hookDrag(final DragPanel v, final String group) {
        final int[] start = { Integer.MIN_VALUE, 0 };
        v.setOnDrag(new DragPanel.OnDrag() {
            public void onDrag(int dx, int dy, boolean done) {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) v.getLayoutParams();
                if (lp == null) return;
                if (start[0] == Integer.MIN_VALUE) { start[0] = lp.x; start[1] = lp.y; }
                // 오른쪽·아래 기준으로 붙은 패널은 좌표가 안쪽으로 셉니다
                boolean fromRight  = (lp.gravity & Gravity.RIGHT)  == Gravity.RIGHT;
                boolean fromBottom = (lp.gravity & Gravity.BOTTOM) == Gravity.BOTTOM;
                lp.x = start[0] + (fromRight  ? -dx : dx);
                lp.y = start[1] + (fromBottom ? -dy : dy);
                try { wm.updateViewLayout(v, lp); } catch (Exception ignored) {}
                if (done) {
                    prefs.setOffset(screen, group, lp.x - dp(MARGIN_DP), lp.y - dp(MARGIN_DP));
                    start[0] = Integer.MIN_VALUE;
                }
            }
        });
    }

    /** 지금 화면에 저장된 자리로 패널을 옮깁니다. */
    private void applyOffsets() {
        place(leftPanel);
        place(rightPanel);
    }

    private void place(ViewGroup v) {
        if (v == null) return;
        Object tag = v.getTag();
        String group = tag == null ? "U" : tag.toString();
        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) v.getLayoutParams();
        if (lp == null) return;
        lp.x = dp(MARGIN_DP) + prefs.offsetX(screen, group);
        lp.y = dp(MARGIN_DP) + prefs.offsetY(screen, group);
        try { wm.updateViewLayout(v, lp); } catch (Exception ignored) {}
    }

    // ── 앞 화면 보기 ────────────────────────────────────────────────────────

    private final Runnable screenTask = new Runnable() {
        public void run() {
            String pkg = foregroundPackage();
            if (pkg != null && !pkg.equals(lastPkg)) {
                lastPkg = pkg;
                String kind = prefs.screenOf(pkg, guessScreen(pkg));
                if (!kind.equals(screen)) {
                    screen = kind;
                    applyOffsets();
                }
                if (prefs.mapOnly()) {
                    int vis = Prefs.S_NAV.equals(kind) ? View.VISIBLE : View.GONE;
                    if (leftPanel  != null) leftPanel.setVisibility(vis);
                    if (rightPanel != null) rightPanel.setVisibility(vis);
                }
            }
            ui.postDelayed(this, SCREEN_MS);
        }
    };

    private String foregroundPackage() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningTaskInfo> t = am.getRunningTasks(1);
            if (t != null && !t.isEmpty() && t.get(0).topActivity != null) {
                return t.get(0).topActivity.getPackageName();
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * 패키지 이름만 보고 짐작합니다. 차에서 실제로 뭐라고 잡히는지는
     * 진단 표시에 그대로 나오고, 설정에서 «이 화면을 카플레이로» 지정할 수 있습니다.
     */
    private String guessScreen(String pkg) {
        String p = pkg.toLowerCase();
        if (p.contains("carplay") || p.contains("iap") || p.contains("apple")) return Prefs.S_CARPLAY;
        if (p.contains("androidauto") || p.contains("projection") || p.contains("gearhead")
                || p.contains("gal")) return Prefs.S_AA;
        if (p.contains("navi") || p.contains("map") || p.contains("hmc") || p.contains("gnavi"))
            return Prefs.S_NAV;
        return Prefs.S_OTHER;
    }

    // ── 차량 상태 ───────────────────────────────────────────────────────────

    private final Runnable pollTask = new Runnable() {
        public void run() {
            refresh();
            ui.postDelayed(this, POLL_MS);
        }
    };

    private void refresh() {
        if (leftPanel == null && rightPanel == null) return;
        bg.post(new Runnable() {
            public void run() {
                final Api.Snapshot s = Api.read(prefs.showPassenger(), prefs.showWheel());
                ui.post(new Runnable() {
                    public void run() { apply(s); }
                });
            }
        });
    }

    private void apply(Api.Snapshot s) {
        if (driverHeat != null) driverHeat.setLevel(Api.levelFor(s.driverRaw, Api.HEAT));
        if (driverVent != null) driverVent.setLevel(Api.levelFor(s.driverRaw, Api.VENT));
        if (passHeat   != null) passHeat.setLevel(Api.levelFor(s.passengerRaw, Api.HEAT));
        if (passVent   != null) passVent.setLevel(Api.levelFor(s.passengerRaw, Api.VENT));
        if (wheelBtn   != null && s.wheelKnown) wheelBtn.setOn(s.wheel);
        if (diagView   != null) {
            diagView.setText(s.diag + "\n화면=" + screen + " (" + lastPkg + ")");
            diagView.setTextColor(s.error == null ? 0xFF9FD9FF : 0xFFFF9E8C);
        }
    }

    // ── 누를 때 ────────────────────────────────────────────────────────────

    private void press(final SeatButton b) {
        if (b.getFunction() == SeatButton.FN_WHEEL) {
            final boolean on = !b.isOn();
            b.setOn(on);                                  // 먼저 보여 주고, 읽어서 바로잡습니다
            bg.post(new Runnable() {
                public void run() { Api.setWheel(on); afterCommand(); }
            });
            return;
        }
        final String seat = (b == passHeat || b == passVent) ? Api.PASSENGER : Api.DRIVER;
        final int fn = b.getFunction();
        final int next = Api.nextLevel(seat, b.getLevel());
        b.setLevel(next);
        if (fn == Api.HEAT) { if (b == driverHeat && driverVent != null) driverVent.setLevel(0);
                              if (b == passHeat   && passVent   != null) passVent.setLevel(0); }
        else                { if (b == driverVent && driverHeat != null) driverHeat.setLevel(0);
                              if (b == passVent   && passHeat   != null) passHeat.setLevel(0); }
        bg.post(new Runnable() {
            public void run() { Api.setSeat(seat, fn, next); afterCommand(); }
        });
    }

    /** 명령을 보낸 뒤 차가 실제로 어떻게 됐는지 조금 기다렸다 읽습니다. */
    private void afterCommand() {
        ui.postDelayed(new Runnable() { public void run() { refresh(); } }, 700);
    }

    private boolean isNight() {
        String mode = prefs.dayNight();
        if ("light".equals(mode)) return false;
        if ("dark".equals(mode))  return true;
        int ui = getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return ui != android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }
}
