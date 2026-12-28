package kr.danmuji.seatmini;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 설정 화면. 레이아웃 XML 없이 코드로 만듭니다 (구버전 aapt 에서 단순합니다).
 *
 *   [왼쪽 탭]  화면 표시 · 버튼 · 자동 · 모양 · 위치 · 차량 상태
 *   [가운데]   고른 탭의 설정 (카드 · 토글 · 칩)
 *   [오른쪽]   늘 보이는 미리보기
 *
 * 바꾸면 그때그때 저장하고, 위젯에 바로 알려 다시 그리게 합니다.
 */
public class MainActivity extends Activity {

    private Prefs prefs;
    private LinearLayout root;            // 가운데 내용
    private LinearLayout rail;            // 왼쪽 탭
    private ScrollView scroll;
    private PreviewScreen preview;
    private LinearLayout screenTabs;
    private TextView status;              // 차량 상태 결과
    private String editScreen = Prefs.S_NAV;     // 위치 조정 대상 화면
    private String tab = T_SHOW;
    private final Handler ui = new Handler();

    private static final String T_SHOW = "show", T_BTN = "btn", T_AUTO = "auto",
                                T_LOOK = "look", T_POS = "pos", T_CAR = "car";

    private static final int BG = 0xFF0F141A, RAIL = 0xFF0B0F14, CARD = 0xFF161D25, SEGBG = 0xFF0E141B,
                             TXT = 0xFFE8EDF4, DIM = 0xFF8A97A8, ON = 0xFF24364A, LINE = 0xFF232C37,
                             ACCENT = 0xFF2BB3FF, HEAT = 0xFFFF4D3D, VENT = 0xFF2BB3FF, WHEEL = 0xFFFFB020;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setBackgroundColor(BG);
        int w = getResources().getDisplayMetrics().widthPixels;

        rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setBackgroundColor(RAIL);
        rail.setPadding(dp(10), dp(16), dp(10), dp(16));
        outer.addView(rail, new LinearLayout.LayoutParams(Math.round(w * 0.11f), ViewGroup.LayoutParams.MATCH_PARENT));

        scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(18), dp(22), dp(24));
        scroll.addView(root);
        outer.addView(scroll, new LinearLayout.LayoutParams(Math.round(w * 0.43f), ViewGroup.LayoutParams.MATCH_PARENT));

        outer.addView(previewBar(), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        setContentView(outer);

        renderRail();
        render();
        updatePreview();
        if (prefs.serviceNeeded()) startService(new Intent(this, OverlayService.class));
    }

    // ── 왼쪽 탭 ─────────────────────────────────────────────────────────────

    private void renderRail() {
        rail.removeAllViews();
        TextView name = new TextView(this);
        name.setText(getString(R.string.app_name));
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        name.setTypeface(null, Typeface.BOLD);
        name.setPadding(dp(6), 0, dp(4), dp(14));
        rail.addView(name);
        railTab(T_SHOW, L.t("화면 표시", "Display"));
        railTab(T_BTN, L.t("버튼", "Buttons"));
        railTab(T_AUTO, L.t("자동", "Auto"));
        railTab(T_LOOK, L.t("모양", "Look"));
        railTab(T_POS, L.t("위치", "Position"));
        View gap = new View(this);
        rail.addView(gap, new LinearLayout.LayoutParams(1, 0, 1f));
        railTab(T_CAR, L.t("차량 상태", "Vehicle"));
    }

    private void railTab(final String id, String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        t.setTypeface(null, Typeface.BOLD);
        boolean sel = id.equals(tab);
        t.setTextColor(sel ? Color.WHITE : DIM);
        if (sel) t.setBackgroundDrawable(round(0xFF1B2734, 12, 0));
        t.setPadding(dp(12), dp(13), dp(8), dp(13));
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tab = id; renderRail(); render(); scroll.scrollTo(0, 0); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(2), 0, dp(2));
        rail.addView(t, lp);
    }

    // ── 가운데 내용 ─────────────────────────────────────────────────────────

    private void render() {
        root.removeAllViews();
        status = null;
        if (T_SHOW.equals(tab))      pageShow();
        else if (T_BTN.equals(tab))  pageButtons();
        else if (T_AUTO.equals(tab)) pageAuto();
        else if (T_LOOK.equals(tab)) pageLook();
        else if (T_POS.equals(tab))  pagePosition();
        else                         pageCar();
    }

    private void pageShow() {
        head(L.t("화면 표시", "Display"), L.t("위젯을 어디에 띄울지 정합니다", "Where the widget appears"));
        LinearLayout c = card();
        row(c, L.t("위젯 켜기", "Widget on"), L.t("끄면 모든 버튼과 12V 표시가 사라집니다", "Off hides every button and the 12V chip"), toggle(prefs.enabled(), new OnToggle() {
            public void on(boolean v) { prefs.setEnabled(v); syncService(); updatePreview(); }
        }));
        row(c, L.t("12V 배터리 잔량", "12V battery level"), L.t("배터리 그림과 %를 늘 띄웁니다", "Always shows a battery icon and %"), toggle(prefs.showBattery(), new OnToggle() {
            public void on(boolean v) { prefs.setShowBattery(v); refreshOverlay(); }
        }));
        group(L.t("보일 화면", "Show on"));
        FlowLayout f = chips();
        for (final String id : new String[] { Prefs.S_NAV, Prefs.S_CARPLAY, Prefs.S_AA, Prefs.S_OTHER }) {
            chip(f, screenLabel(id), 0, prefs.showOn(id), new OnToggle() {
                public void on(boolean v) { prefs.setShowOn(id, v); refreshOverlay(); }
            });
        }
        hint(L.t("카플레이 · 안드로이드 오토에서는 지도가 아니어도 뜹니다 (헤드유닛이 그 안의 화면을 알려 주지 않습니다).", "On CarPlay · Android Auto the buttons show even without a map (the head unit doesn't tell apps what the phone shows)."));
        LinearLayout c2 = card();
        row(c2, L.t("진단 표시", "Diagnostics"), L.t("문제가 있을 때만 켜서 확인", "Turn on only to troubleshoot"), toggle(prefs.diagnostic(), new OnToggle() {
            public void on(boolean v) { prefs.setDiagnostic(v); refreshOverlay(); }
        }));
    }

    private void pageButtons() {
        head(L.t("버튼", "Buttons"), L.t("눌러서 보일 버튼을 고르세요", "Tap to choose the buttons to show"));
        group(L.t("앞좌석", "Front seats"));
        FlowLayout f = chips();
        chip(f, L.t("운전석 열선", "Driver heat"), HEAT, prefs.showDriverHeat(), new OnToggle() {
            public void on(boolean v) { prefs.setShowDriverHeat(v); refreshOverlay(); } });
        chip(f, L.t("운전석 통풍", "Driver vent"), VENT, prefs.showDriverVent(), new OnToggle() {
            public void on(boolean v) { prefs.setShowDriverVent(v); refreshOverlay(); } });
        chip(f, L.t("조수석 열선", "Passenger heat"), HEAT, prefs.showPassHeat(), new OnToggle() {
            public void on(boolean v) { prefs.setShowPassHeat(v); refreshOverlay(); } });
        chip(f, L.t("조수석 통풍", "Passenger vent"), VENT, prefs.showPassVent(), new OnToggle() {
            public void on(boolean v) { prefs.setShowPassVent(v); refreshOverlay(); } });
        chip(f, L.t("핸들 열선", "Wheel heat"), WHEEL, prefs.showWheel(), new OnToggle() {
            public void on(boolean v) { prefs.setShowWheel(v); refreshOverlay(); } });
        group(L.t("뒷좌석", "Rear seats"));
        FlowLayout r = chips();
        chip(r, L.t("뒤 왼쪽 열선", "Rear left heat"), HEAT, prefs.showRearLeft(), new OnToggle() {
            public void on(boolean v) { prefs.setShowRearLeft(v); refreshOverlay(); } });
        chip(r, L.t("뒤 오른쪽 열선", "Rear right heat"), HEAT, prefs.showRearRight(), new OnToggle() {
            public void on(boolean v) { prefs.setShowRearRight(v); refreshOverlay(); } });
        LinearLayout c = card();
        row(c, L.t("글자 라벨", "Text labels"), L.t("끄면 아이콘만", "Off shows icons only"), toggle(prefs.showLabels(), new OnToggle() {
            public void on(boolean v) { prefs.setShowLabels(v); refreshOverlay(); } }));
        row(c, L.t("열선이 먼저", "Heat first"), L.t("세로: 위 · 가로: 왼쪽", "Vertical: top · horizontal: left"), toggle(prefs.heatFirst(), new OnToggle() {
            public void on(boolean v) { prefs.setHeatFirst(v); refreshOverlay(); } }));
    }

    private void pageAuto() {
        head(L.t("자동", "Auto"), L.t("시동 걸 때 켜고, 시간이 지나면 낮춥니다", "Turns on at start-up and steps down over time"));
        LinearLayout c = card();
        String last = prefs.autoLast();
        row(c, L.t("자동 시트 (외기 온도)", "Auto seat (outside temperature)"), L.t("최근: ", "Last: ") + (last.length() == 0 ? L.t("아직 없음", "none yet") : last),
                toggle(prefs.autoOn(), new OnToggle() {
                    public void on(boolean v) { prefs.setAutoOn(v); syncService(); } }));
        LinearLayout cold = hbox();
        cold.addView(tempStepper(true));
        cold.addView(seg(new String[] { L.t("끔", "Off"), "1", "2", "3" }, new String[] { "0", "1", "2", "3" },
                String.valueOf(prefs.autoColdLevel()), new Pick() {
                    public void on(String v) { prefs.setAutoColdLevel(Integer.parseInt(v)); } }));
        row(c, L.t("추울 때 · 열선", "Cold · heat"), null, cold);
        row(c, L.t("핸들 열선도 켜기", "Wheel heat too"), L.t("추울 때", "When cold"), toggle(prefs.autoColdWheel(), new OnToggle() {
            public void on(boolean v) { prefs.setAutoColdWheel(v); } }));
        LinearLayout hot = hbox();
        hot.addView(tempStepper(false));
        hot.addView(seg(new String[] { L.t("끔", "Off"), "1", "2", "3" }, new String[] { "0", "1", "2", "3" },
                String.valueOf(prefs.autoHotLevel()), new Pick() {
                    public void on(String v) { prefs.setAutoHotLevel(Integer.parseInt(v)); } }));
        row(c, L.t("더울 때 · 통풍", "Hot · ventilation"), null, hot);
        row(c, L.t("조수석도 같이", "Passenger too"), L.t("끄면 운전석만", "Off means driver only"), toggle(prefs.autoPassenger(), new OnToggle() {
            public void on(boolean v) { prefs.setAutoPassenger(v); } }));

        group(L.t("자동 단계 낮추기", "Automatic step-down"));
        LinearLayout t = card();
        timerRow(t, L.t("3단 → 2단", "Level 3 → 2"), "t32", prefs.timer32On());
        timerRow(t, L.t("2단 → 1단", "Level 2 → 1"), "t21", prefs.timer21On());
        timerRow(t, L.t("핸들 열선 끄기", "Wheel heat off"), "woff", prefs.wheelOffOn());
        hint(L.t("열선·통풍 모두 적용. 직접 단계를 바꾸면 그때부터 다시 셉니다. 뒷좌석은 «강 → 약» 에 3단 → 2단 설정을 씁니다.", "Applies to heating and ventilation. Changing a level yourself restarts the count. Rear seats use the 3 → 2 setting for high → low."));
    }

    private void pageLook() {
        head(L.t("모양", "Look"), L.t("오른쪽 미리보기에 바로 반영됩니다", "Changes show in the preview right away"));
        LinearLayout c = card();
        row(c, L.t("배치", "Layout"), null, seg(new String[] { L.t("좌우 분리", "Split"), L.t("좌하단", "Bottom left"), L.t("우하단", "Bottom right"), L.t("하단중앙", "Bottom center") },
                new String[] { Prefs.L_SPLIT, Prefs.L_BL, Prefs.L_BR, Prefs.L_BC }, prefs.layout(), new Pick() {
                    public void on(String v) { prefs.setLayout(v); refreshOverlay(); } }));
        row(c, L.t("방향", "Direction"), null, seg(new String[] { L.t("세로", "Vertical"), L.t("가로", "Horizontal") }, new String[] { "v", "h" },
                prefs.horizontal() ? "h" : "v", new Pick() {
                    public void on(String v) { prefs.setHorizontal("h".equals(v)); refreshOverlay(); } }));
        row(c, L.t("크기", "Size"), null, seg(new String[] { L.t("아주 작게", "X-small"), L.t("작게", "Small"), L.t("보통", "Medium"), L.t("크게", "Large") },
                new String[] { String.valueOf(Prefs.XSMALL), String.valueOf(Prefs.SMALL),
                               String.valueOf(Prefs.MEDIUM), String.valueOf(Prefs.LARGE) },
                String.valueOf(prefs.size()), new Pick() {
                    public void on(String v) { prefs.setSize(Integer.parseInt(v)); refreshOverlay(); } }));
        row(c, L.t("테마", "Theme"), null, seg(Theme.labels(), Theme.ALL, prefs.theme(), new Pick() {
            public void on(String v) { prefs.setTheme(v); refreshOverlay(); } }));
        row(c, L.t("주간 · 야간", "Day · night"), null, seg(new String[] { L.t("항상 다크", "Always dark"), L.t("항상 라이트", "Always light"), L.t("차 설정", "Car setting") },
                new String[] { "dark", "light", "auto" }, prefs.dayNight(), new Pick() {
                    public void on(String v) { prefs.setDayNight(v); refreshOverlay(); } }));
    }

    private void pagePosition() {
        head(L.t("위치 · ", "Position · ") + screenLabel(editScreen), L.t("지도 위에서 2초 꾹 눌러 옮길 수도 있습니다 (파란 테두리 → ✕ 로 고정)", "On the map, hold a group for 2 s to move it (blue outline → tap ✕ to lock)"));
        hint(L.t("화면마다 따로 저장됩니다. 조정할 화면은 오른쪽 미리보기 위에서 고르세요.", "Saved per screen. Pick the screen above the preview on the right."));
        LinearLayout c = card();
        if (Prefs.L_SPLIT.equals(prefs.layout())) {
            if (prefs.anyLeft())  nudgeRow(c, L.t("왼쪽 묶음", "Left group"), "L");
            if (prefs.anyRight()) nudgeRow(c, L.t("오른쪽 묶음", "Right group"), "R");
        } else {
            nudgeRow(c, L.t("위젯", "Widget"), "U");
        }
        if (prefs.showBattery()) nudgeRow(c, L.t("12V 배터리", "12V battery"), "B");
        LinearLayout c2 = card();
        LinearLayout reset = hbox();
        reset.addView(smallBtn(L.t("이 화면", "This screen"), new View.OnClickListener() {
            public void onClick(View v) { prefs.resetOffsets(editScreen); refreshOverlay(); render(); } }));
        reset.addView(smallBtn(L.t("모든 화면", "All screens"), new View.OnClickListener() {
            public void onClick(View v) { prefs.resetAllOffsets(); refreshOverlay(); render(); } }));
        row(c2, L.t("기본 위치로", "Reset position"), null, reset);
    }

    private void pageCar() {
        head(L.t("차량 상태", "Vehicle"), L.t("값이 제대로 들어오는지 확인합니다", "Check that the car's values come through"));
        LinearLayout c = card();
        LinearLayout tools = hbox();
        tools.addView(smallBtn(L.t("읽기", "Read"), new View.OnClickListener() {
            public void onClick(View v) { testRead(); } }));
        row(c, L.t("차량 상태 읽기", "Read vehicle status"), L.t("HMG-API 에서 지금 값을 읽어 옵니다", "Reads the current values from HMG-API"), tools);
        status = new TextView(this);
        status.setTextColor(DIM);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        status.setLineSpacing(dp(3), 1f);
        status.setText(L.t("「읽기」를 누르세요.", "Tap «Read»."));
        status.setPadding(dp(20), dp(4), dp(20), dp(14));
        c.addView(status);

        LinearLayout c2 = card();
        LinearLayout redraw = hbox();
        redraw.addView(smallBtn(L.t("다시 그리기", "Redraw"), new View.OnClickListener() {
            public void onClick(View v) { refreshOverlay(); } }));
        row(c2, L.t("위젯 다시 그리기", "Redraw the widget"), null, redraw);
        LinearLayout clear = hbox();
        clear.addView(smallBtn(L.t("지우기", "Clear"), new View.OnClickListener() {
            public void onClick(View v) { prefs.clearScreenAssignments(); refreshOverlay(); } }));
        row(c2, L.t("화면 지정 지우기", "Clear screen assignments"), L.t("진단 표시의 화면 이름이 틀려 지정했던 것을 지웁니다", "Clears screen names you assigned when diagnostics showed the wrong one"), clear);
        hint(L.t("차량 제어는 HMG-API 의 심사된 명령(seat_heat · seat_vent · wheel_heat)만 씁니다.\n", "Controls the car only with HMG-API's reviewed commands (seat_heat · seat_vent · wheel_heat).\n")
           + L.t("로그를 뒤지지 않고, 차량 네트워크에 직접 쓰지 않습니다.", "It reads no logs and never writes to the vehicle network directly."));
    }

    // ── 부품: 제목 · 카드 · 줄 ──────────────────────────────────────────────

    private void head(String title, String sub) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        t.setTypeface(null, Typeface.BOLD);
        root.addView(t);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(DIM);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        s.setPadding(0, dp(2), 0, dp(14));
        root.addView(s);
    }

    private void group(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(DIM);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(4), dp(4), 0, dp(6));
        root.addView(t);
    }

    private void hint(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xFF647182);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        t.setPadding(dp(4), 0, dp(4), dp(12));
        root.addView(t);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundDrawable(round(CARD, 14, LINE));
        c.setPadding(0, dp(2), 0, dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(12));
        root.addView(c, lp);
        return c;
    }

    /** 카드 안 한 줄: [제목 / 설명]          [오른쪽 컨트롤]. 줄 사이에는 가는 선. */
    private LinearLayout row(LinearLayout card, String title, String desc, View control) {
        if (card.getChildCount() > 0) {
            View line = new View(this);
            line.setBackgroundColor(LINE);
            card.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        LinearLayout r = hbox();
        r.setMinimumHeight(dp(56));
        r.setPadding(dp(18), dp(10), dp(14), dp(10));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(TXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        t.setTypeface(null, Typeface.BOLD);
        texts.addView(t);
        if (desc != null) {
            TextView d = new TextView(this);
            d.setText(desc);
            d.setTextColor(DIM);
            d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            d.setPadding(0, dp(2), 0, 0);
            texts.addView(d);
        }
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (control != null) r.addView(control);
        card.addView(r);
        return r;
    }

    private LinearLayout hbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private GradientDrawable round(int color, int radiusDp, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private TextView smallBtn(String label, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextColor(0xFFCFD8E3);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        b.setTypeface(null, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setMinWidth(dp(40));
        b.setBackgroundDrawable(round(0xFF1F2832, 10, 0));
        b.setPadding(dp(12), dp(9), dp(12), dp(9));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), 0, 0, 0);
        b.setLayoutParams(lp);
        return b;
    }

    // ── 부품: 토글 ──────────────────────────────────────────────────────────

    private interface OnToggle { void on(boolean v); }

    private View toggle(boolean value, final OnToggle cb) {
        final Toggle t = new Toggle(this, value);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { t.set(!t.on); cb.on(t.on); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(52), dp(30));
        lp.setMargins(dp(10), 0, 0, 0);
        t.setLayoutParams(lp);
        return t;
    }

    /** 켜고 끄는 스위치. 켜지면 파란 바탕에 흰 동그라미가 오른쪽으로. */
    private static final class Toggle extends View {
        boolean on;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        Toggle(Context c, boolean on) { super(c); this.on = on; setClickable(true); }
        void set(boolean v) { on = v; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), rad = h / 2f;
            p.setColor(on ? ACCENT : 0xFF3A4552);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, rad, rad, p);
            p.setColor(Color.WHITE);
            float cr = rad - h * 0.1f;
            c.drawCircle(on ? w - rad : rad, rad, cr, p);
        }
    }

    // ── 부품: 칩 ────────────────────────────────────────────────────────────

    private FlowLayout chips() {
        FlowLayout f = new FlowLayout(this, dp(8));
        f.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout c = card();
        c.addView(f);
        return f;
    }

    /** 누르면 켜지는 칩. dot 이 0 이 아니면 앞에 색 점 (열선·통풍·핸들 구분). */
    private void chip(FlowLayout parent, String label, final int dot, boolean value, final OnToggle cb) {
        final TextView t = new TextView(this) {
            final Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                super.onDraw(c);
                if (dot != 0) {
                    pp.setColor(dot);
                    c.drawCircle(dp(15), getHeight() / 2f, dp(4.5f), pp);
                }
            }
        };
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dot != 0 ? dp(27) : dp(14), dp(10), dp(14), dp(10));
        final boolean[] on = { value };
        styleChip(t, on[0]);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { on[0] = !on[0]; styleChip(t, on[0]); cb.on(on[0]); }
        });
        parent.addView(t);
    }

    private void styleChip(TextView t, boolean on) {
        t.setTextColor(on ? Color.WHITE : DIM);
        int l = t.getPaddingLeft(), tp = t.getPaddingTop(), rr = t.getPaddingRight(), b = t.getPaddingBottom();
        t.setBackgroundDrawable(on ? round(0xFF1B3045, 11, 0xFF3B8FD0) : round(0xFF1D2630, 11, 0));
        t.setPadding(l, tp, rr, b);
    }

    /** 칩을 줄 바꿈하며 늘어놓는 간단한 레이아웃 (안드로이드 4.4 에는 없음). */
    private static final class FlowLayout extends ViewGroup {
        private final int gap;
        FlowLayout(Context c, int gap) { super(c); this.gap = gap; }
        @Override protected void onMeasure(int ws, int hs) {
            int maxW = MeasureSpec.getSize(ws) - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, lineH = 0;
            int any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                v.measure(any, any);
                if (x > 0 && x + v.getMeasuredWidth() > maxW) { x = 0; y += lineH + gap; lineH = 0; }
                x += v.getMeasuredWidth() + gap;
                lineH = Math.max(lineH, v.getMeasuredHeight());
            }
            setMeasuredDimension(MeasureSpec.getSize(ws), y + lineH + getPaddingTop() + getPaddingBottom());
        }
        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            int maxW = r - l - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, lineH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
                if (x > 0 && x + w > maxW) { x = 0; y += lineH + gap; lineH = 0; }
                v.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
                x += w + gap;
                lineH = Math.max(lineH, h);
            }
        }
    }

    // ── 부품: 세그먼트 ──────────────────────────────────────────────────────

    private interface Pick { void on(String value); }

    private LinearLayout seg(String[] labels, final String[] values, String current, final Pick pick) {
        LinearLayout l = hbox();
        l.setBackgroundDrawable(round(SEGBG, 10, 0));
        l.setPadding(dp(3), dp(3), dp(3), dp(3));
        final TextView[] items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String v = values[i];
            final TextView t = new TextView(this);
            items[i] = t;
            t.setText(labels[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            t.setTypeface(null, Typeface.BOLD);
            markSeg(t, v.equals(current));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    for (TextView o : items) markSeg(o, o == t);   // 누른 칸으로 선택 표시를 바로 옮김
                    pick.on(v);
                }
            });
            l.addView(t);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), 0, 0, 0);
        l.setLayoutParams(lp);
        return l;
    }

    private void markSeg(TextView t, boolean sel) {
        t.setTextColor(sel ? Color.WHITE : DIM);
        t.setBackgroundDrawable(sel ? round(ON, 8, 0) : null);
        t.setPadding(dp(11), dp(8), dp(11), dp(8));
    }

    // ── 부품: 숫자 조절 ─────────────────────────────────────────────────────

    /** [−] 5°C 이하 [+]. 추운 쪽은 더운 쪽보다 항상 낮게 둡니다. */
    private View tempStepper(final boolean cold) {
        LinearLayout l = hbox();
        final TextView value = new TextView(this);
        value.setTextColor(cold ? 0xFFFF7A6B : 0xFF5CC4FF);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        value.setTypeface(null, Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(dp(78));
        final String suffix = cold ? L.t(" 이하", " or below") : L.t(" 이상", " or above");
        value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix);
        l.addView(smallBtn("−", new View.OnClickListener() {
            public void onClick(View v) { stepTemp(cold, -1); value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix); } }));
        l.addView(value);
        l.addView(smallBtn("+", new View.OnClickListener() {
            public void onClick(View v) { stepTemp(cold, 1); value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix); } }));
        return l;
    }

    private void stepTemp(boolean cold, int d) {
        if (cold) prefs.setAutoColdC(Math.max(-20, Math.min(prefs.autoHotC() - 1, prefs.autoColdC() + d)));
        else      prefs.setAutoHotC(Math.min(40, Math.max(prefs.autoColdC() + 1, prefs.autoHotC() + d)));
    }

    /** 타이머 한 줄: 이름   [−] 20분 뒤 [+]   [토글]   (5~60분, 5분 단위) */
    private void timerRow(LinearLayout card, String label, final String key, boolean on) {
        LinearLayout l = hbox();
        final TextView value = new TextView(this);
        value.setTextColor(TXT);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        value.setTypeface(null, Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(dp(70));
        value.setText(minOf(key) + L.t("분 뒤", " min"));
        l.addView(smallBtn("−", new View.OnClickListener() {
            public void onClick(View v) { value.setText(stepMin(key, -5) + L.t("분 뒤", " min")); } }));
        l.addView(value);
        l.addView(smallBtn("+", new View.OnClickListener() {
            public void onClick(View v) { value.setText(stepMin(key, 5) + L.t("분 뒤", " min")); } }));
        l.addView(toggle(on, new OnToggle() {
            public void on(boolean v) {
                if ("t32".equals(key)) prefs.setTimer32On(v);
                else if ("t21".equals(key)) prefs.setTimer21On(v);
                else prefs.setWheelOffOn(v);
                syncService();
            }
        }));
        row(card, label, null, l);
    }

    private int minOf(String key) {
        return "t32".equals(key) ? prefs.timer32Min() : "t21".equals(key) ? prefs.timer21Min() : prefs.wheelOffMin();
    }

    private int stepMin(String key, int d) {
        int v = Math.max(5, Math.min(60, minOf(key) + d));
        if ("t32".equals(key)) prefs.setTimer32Min(v);
        else if ("t21".equals(key)) prefs.setTimer21Min(v);
        else prefs.setWheelOffMin(v);
        return v;
    }

    // ── 위치 ────────────────────────────────────────────────────────────────

    /** 한 묶음: 이름 (가로·세로 값)      [◀][▶][▲][▼]  — 4 칸씩 밉니다. */
    private void nudgeRow(LinearLayout card, String label, final String group) {
        LinearLayout l = hbox();
        l.addView(nudge("◀", group, -4, 0));
        l.addView(nudge("▶", group, 4, 0));
        l.addView(nudge("▲", group, 0, -4));
        l.addView(nudge("▼", group, 0, 4));
        row(card, label, L.t("가로 ", "X ") + prefs.offsetX(editScreen, group) + L.t(" · 세로 ", " · Y ") + prefs.offsetY(editScreen, group), l);
    }

    private View nudge(String label, final String group, final int dx, final int dy) {
        return smallBtn(label, new View.OnClickListener() {
            public void onClick(View v) {
                // 저장값은 붙은 가장자리에서 안쪽으로 셉니다. 오른쪽·아래에 붙은 묶음은
                // 부호를 뒤집어야 ▶ 가 화면에서 오른쪽, ▼ 가 아래로 갑니다.
                int g = PanelFactory.gravityFor(group, prefs.layout());
                int sx = (g & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.RIGHT  ? -dx : dx;
                int sy = (g & Gravity.VERTICAL_GRAVITY_MASK)   == Gravity.BOTTOM ? -dy : dy;
                prefs.nudge(editScreen, group, sx, sy);
                refreshOverlay();
                render();
            }
        });
    }

    // ── 동작 ────────────────────────────────────────────────────────────────

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void refreshOverlay() {
        updatePreview();
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(OverlayService.ACTION_REFRESH);
        try { startService(i); } catch (Exception ignored) {}
    }

    /** 위젯·자동 시트·자동 단계 낮추기 중 하나라도 켜져 있으면 서비스를 띄우고, 다 꺼지면 내립니다. */
    private void syncService() {
        Intent i = new Intent(this, OverlayService.class);
        if (prefs.serviceNeeded()) { startService(i); refreshOverlay(); }
        else stopService(i);
    }

    /** 차량 값이 실제로 들어오는지 확인합니다. 실패하면 그 이유가 그대로 나옵니다. */
    private void testRead() {
        if (status == null) return;
        status.setText(L.t("읽는 중…", "Reading…"));
        new Thread(new Runnable() {
            public void run() {
                final Api.Snapshot s = Api.read(true, true, true, true);
                final int bat = Api.battery12v();
                ui.post(new Runnable() {
                    public void run() {
                        if (status == null) return;
                        status.setText(s.diag.replace("  ", "\n") + "\nbattery12v.soc=" + (bat < 0 ? "-" : bat + "%"));
                        status.setTextColor(s.error == null ? ACCENT : 0xFFFF9E8C);
                    }
                });
            }
        }).start();
    }

    // ── 미리보기 ────────────────────────────────────────────────────────────

    /** 오른쪽에 늘 떠 있는 미리보기: 위에 화면 고르기, 아래에 줄인 헤드유닛 화면. */
    private View previewBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(0xFF0A0E13);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = dp(14);
        bar.setPadding(p, dp(16), p, p);

        screenTabs = new LinearLayout(this);
        screenTabs.setOrientation(LinearLayout.VERTICAL);
        bar.addView(screenTabs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        preview = new PreviewScreen(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(10), 0, 0);
        bar.addView(preview, lp);
        return bar;
    }

    private void updatePreview() {
        if (preview == null) return;
        preview.show(prefs, editScreen);

        screenTabs.removeAllViews();
        TextView cap = new TextView(this);
        cap.setText(L.t("미리보기 · ", "Preview · ") + Theme.labelOf(prefs.theme()) + L.t(" 테마", " theme"));
        cap.setTextColor(DIM);
        cap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        cap.setTypeface(null, Typeface.BOLD);
        cap.setPadding(dp(4), 0, 0, dp(8));
        screenTabs.addView(cap);
        LinearLayout tabs = hbox();
        String[] ids = { Prefs.S_NAV, Prefs.S_CARPLAY, Prefs.S_AA, Prefs.S_OTHER };
        for (final String id : ids) {
            TextView t = new TextView(this);
            t.setText(screenLabel(id) + (prefs.showOn(id) ? "" : L.t(" · 숨김", " · hidden")));
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            t.setTypeface(null, Typeface.BOLD);
            boolean sel = id.equals(editScreen);
            t.setTextColor(sel ? Color.WHITE : DIM);
            t.setBackgroundDrawable(round(sel ? 0xFF1B2734 : 0xFF141B23, 10, 0));
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(9), dp(4), dp(9));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { editScreen = id; updatePreview(); if (T_POS.equals(tab)) render(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            tabs.addView(t, lp);
        }
        screenTabs.addView(tabs);
    }

    private static String screenLabel(String id) {
        if (Prefs.S_CARPLAY.equals(id)) return L.t("카플레이", "CarPlay");
        if (Prefs.S_AA.equals(id))      return L.t("안드로이드 오토", "Android Auto");
        if (Prefs.S_OTHER.equals(id))   return L.t("그 외 앱", "Other apps");
        return L.t("순정 내비", "Stock navigation");
    }
}
