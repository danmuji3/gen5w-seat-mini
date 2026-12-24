package kr.danmuji.seatmini;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 설정 화면. 레이아웃 XML 없이 코드로 만듭니다 (구버전 aapt 에서 단순합니다).
 * 바꾸면 그때그때 저장하고, 위젯에 바로 알려 다시 그리게 합니다.
 */
public class MainActivity extends Activity {

    private Prefs prefs;
    private LinearLayout root;
    private TextView status;
    private PreviewScreen preview;
    private LinearLayout screenTabs;
    private String editScreen = Prefs.S_NAV;     // 위치 조정 대상 화면
    private final Handler ui = new Handler();

    private static final int BG = 0xFF12171E, CARD = 0xFF0D1218, TXT = 0xFFE8EDF4,
                             DIM = 0xFF8A97A8, ON = 0xFF223246, LINE = 0xFF2E3845,
                             ACCENT = 0xFF2BB3FF;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);

        // 왼쪽: 설정(스크롤) · 오른쪽: 늘 보이는 미리보기
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setBackgroundColor(BG);

        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        outer.addView(sv, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        int sideW = Math.round(getResources().getDisplayMetrics().widthPixels * 0.55f);
        outer.addView(previewBar(), new LinearLayout.LayoutParams(sideW,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(outer);

        render();
        updatePreview();
        if (prefs.serviceNeeded()) startService(new Intent(this, OverlayService.class));
    }

    // ── 화면 만들기 ────────────────────────────────────────────────────────

    private void render() {
        root.removeAllViews();

        title(getString(R.string.app_name) + " 설정");

        status = new TextView(this);
        status.setTextColor(DIM);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        status.setText("차량 상태를 읽어 확인해 보세요.");
        root.addView(status);

        space(10);
        LinearLayout tools = row();
        tools.addView(btn("차량 상태 읽기", new View.OnClickListener() {
            public void onClick(View v) { testRead(); }
        }));
        tools.addView(btn("위젯 다시 그리기", new View.OnClickListener() {
            public void onClick(View v) { refreshOverlay(); }
        }));
        root.addView(tools);

        section("보이기");
        check("위젯 켜기 (끄면 모든 버튼이 사라짐)", prefs.enabled(), new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                prefs.setEnabled(v);
                updatePreview();
                syncService();
            }
        });
        hint("보일 화면 — 체크한 화면에서만 뜨고, 차량 메뉴 같은 그 외 앱에서는 숨습니다.");
        LinearLayout vis = row();
        for (final String id : new String[] { Prefs.S_NAV, Prefs.S_CARPLAY, Prefs.S_AA, Prefs.S_OTHER }) {
            vis.addView(check2(screenLabel(id), prefs.showOn(id), new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean v) {
                    prefs.setShowOn(id, v);
                    refreshOverlay();
                }
            }));
        }
        root.addView(vis);
        check("글자 라벨 (끄면 아이콘만)", prefs.showLabels(), set("labels"));
        check("열선이 먼저 (세로: 위, 가로: 왼쪽)", prefs.heatFirst(), set("heatfirst"));
        check("12V 배터리 잔량 표시 (늘 떠 있음)", prefs.showBattery(), set("battery"));
        check("진단 표시 (차에서 확인용)", prefs.diagnostic(), set("diag"));

        section("버튼 켜고 끄기");
        LinearLayout r1 = row();
        r1.addView(check2("운전석 열선", prefs.showDriverHeat(), set("dh")));
        r1.addView(check2("운전석 통풍", prefs.showDriverVent(), set("dv")));
        r1.addView(check2("핸들 열선",   prefs.showWheel(),      set("wheel")));
        root.addView(r1);
        LinearLayout r2 = row();
        r2.addView(check2("조수석 열선", prefs.showPassHeat(), set("ph")));
        r2.addView(check2("조수석 통풍", prefs.showPassVent(), set("pv")));
        r2.addView(check2("", false, null));          // 줄 맞춤용 빈칸
        root.addView(r2);
        LinearLayout r3 = row();
        r3.addView(check2("뒤 왼쪽 열선",   prefs.showRearLeft(),  set("rl")));
        r3.addView(check2("뒤 오른쪽 열선", prefs.showRearRight(), set("rr")));
        r3.addView(check2("", false, null));
        root.addView(r3);

        autoSection();

        section("배치");
        segment(new String[] { "좌우 분리", "통합 좌하단", "통합 우하단", "통합 하단중앙" },
                new String[] { Prefs.L_SPLIT, Prefs.L_BL, Prefs.L_BR, Prefs.L_BC },
                prefs.layout(), new Pick() {
                    public void on(String v) { prefs.setLayout(v); refreshOverlay(); render(); }
                });

        section("버튼 방향");
        segment(new String[] { "세로로 쌓기", "가로로 늘어놓기" }, new String[] { "v", "h" },
                prefs.horizontal() ? "h" : "v", new Pick() {
                    public void on(String v) { prefs.setHorizontal("h".equals(v)); refreshOverlay(); }
                });

        section("크기");
        segment(new String[] { "아주 작게", "작게", "보통", "크게" },
                new String[] { String.valueOf(Prefs.XSMALL), String.valueOf(Prefs.SMALL),
                               String.valueOf(Prefs.MEDIUM), String.valueOf(Prefs.LARGE) },
                String.valueOf(prefs.size()), new Pick() {
                    public void on(String v) { prefs.setSize(Integer.parseInt(v)); refreshOverlay(); }
                });

        section("테마");
        segment(Theme.LABELS, Theme.ALL, prefs.theme(), new Pick() {
            public void on(String v) { prefs.setTheme(v); refreshOverlay(); }
        });

        section("주간 · 야간");
        segment(new String[] { "항상 다크", "항상 라이트", "차 설정 따라가기" },
                new String[] { "dark", "light", "auto" }, prefs.dayNight(), new Pick() {
                    public void on(String v) { prefs.setDayNight(v); refreshOverlay(); }
                });

        section("위치 조정 · " + screenLabel(editScreen));
        hint("화면마다 따로 저장됩니다. 조정할 화면은 오른쪽 미리보기 위에서 고르세요.\n"
           + "지도 위에서 옮기려면 버튼 묶음을 2초 꾹 누르세요 — 파란 테두리가 뜨면 끌어서 옮기고, ✕ 를 누르면 고정됩니다.");

        if (Prefs.L_SPLIT.equals(prefs.layout())) {
            if (prefs.anyLeft())
                nudgeGroup("왼쪽 묶음", "L");
            if (prefs.anyRight()) nudgeGroup("오른쪽 묶음", "R");
        } else {
            nudgeGroup("위젯", "U");
        }
        if (prefs.showBattery()) nudgeGroup("12V 배터리", "B");

        space(8);
        LinearLayout resets = row();
        resets.addView(btn("이 화면 기본 위치로", new View.OnClickListener() {
            public void onClick(View v) { prefs.resetOffsets(editScreen); refreshOverlay(); render(); }
        }));
        resets.addView(btn("모든 화면 기본 위치로", new View.OnClickListener() {
            public void onClick(View v) { prefs.resetAllOffsets(); refreshOverlay(); render(); }
        }));
        root.addView(resets);

        section("화면 알아보기");
        hint("카플레이를 띄운 채 이 화면을 열고, 진단 표시에 나온 이름이 틀리면 여기서 지정하세요.\n"
           + "지정한 내용은 위젯이 바로 따릅니다.");
        LinearLayout assign = row();
        assign.addView(btn("지정 모두 지우기", new View.OnClickListener() {
            public void onClick(View v) { prefs.clearScreenAssignments(); refreshOverlay(); }
        }));
        root.addView(assign);

        space(20);
        hint("차량 제어는 HMG-API 의 심사된 명령(seat_heat · seat_vent · wheel_heat)만 씁니다.\n"
           + "로그를 뒤지지 않고, 차량 네트워크에 직접 쓰지 않습니다.");
        space(24);
    }

    // ── 조각들 ──────────────────────────────────────────────────────────────

    private interface Pick { void on(String value); }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void title(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, 0, 0, dp(10));
        root.addView(t);
    }

    private void section(String s) {
        space(16);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(DIM);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, 0, 0, dp(6));
        root.addView(t);
    }

    private void hint(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xFF647182);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        t.setPadding(0, 0, 0, dp(6));
        root.addView(t);
    }

    private void space(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        root.addView(v);
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private Button btn(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TXT);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        b.setAllCaps(false);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1A212A);
        g.setStroke(dp(1), LINE);
        g.setCornerRadius(dp(8));
        b.setBackgroundDrawable(g);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private void check(String label, boolean value, CompoundButton.OnCheckedChangeListener l) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextColor(TXT);
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        c.setChecked(value);
        c.setOnCheckedChangeListener(l);
        root.addView(c);
    }

    /** 바꾸면 저장하고 위젯을 다시 그리게 하는 공통 처리. */
    private CompoundButton.OnCheckedChangeListener set(final String what) {
        return new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                if ("dh".equals(what))             prefs.setShowDriverHeat(v);
                else if ("dv".equals(what))        prefs.setShowDriverVent(v);
                else if ("ph".equals(what))        prefs.setShowPassHeat(v);
                else if ("pv".equals(what))        prefs.setShowPassVent(v);
                else if ("rl".equals(what))        prefs.setShowRearLeft(v);
                else if ("rr".equals(what))        prefs.setShowRearRight(v);
                else if ("wheel".equals(what))     prefs.setShowWheel(v);
                else if ("battery".equals(what))   prefs.setShowBattery(v);
                else if ("labels".equals(what))    prefs.setShowLabels(v);
                else if ("heatfirst".equals(what)) prefs.setHeatFirst(v);
                else if ("diag".equals(what))      prefs.setDiagnostic(v);
                refreshOverlay();
                if (!"labels".equals(what) && !"diag".equals(what) && !"heatfirst".equals(what)) {
                    render();                       // 위치 조정 묶음이 바뀝니다
                }
            }
        };
    }

    /** 한 줄에 셋씩 놓는 체크박스. label 이 비면 자리만 차지합니다. */
    private View check2(String label, boolean value, CompoundButton.OnCheckedChangeListener l) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (l == null) {
            View v = new View(this);
            v.setLayoutParams(lp);
            return v;
        }
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextColor(TXT);
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        c.setChecked(value);
        c.setOnCheckedChangeListener(l);
        c.setLayoutParams(lp);
        return c;
    }

    private void segment(String[] labels, final String[] values, String current, final Pick pick) {
        LinearLayout l = row();
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(CARD);
        bgd.setCornerRadius(dp(9));
        l.setBackgroundDrawable(bgd);
        l.setPadding(dp(4), dp(4), dp(4), dp(4));
        final TextView[] items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String v = values[i];
            final TextView t = new TextView(this);
            items[i] = t;
            t.setText(labels[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            markSegment(t, v.equals(current));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    // 누른 칸으로 선택 표시를 바로 옮깁니다 (전에는 처음 값에 그대로 남아 있었음)
                    for (TextView o : items) markSegment(o, o == t);
                    pick.on(v);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            l.addView(t, lp);
        }
        root.addView(l);
    }

    private void markSegment(TextView t, boolean sel) {
        t.setTextColor(sel ? Color.WHITE : DIM);
        if (sel) {
            GradientDrawable g = new GradientDrawable();
            g.setColor(ON);
            g.setStroke(dp(1), 0x4D2BB3FF);
            g.setCornerRadius(dp(7));
            t.setBackgroundDrawable(g);
        } else {
            t.setBackgroundDrawable(null);
        }
        t.setPadding(dp(6), dp(9), dp(6), dp(9));
    }

    /** 한 묶음의 가로·세로를 4px 씩 미는 줄. */
    private void nudgeGroup(String label, final String group) {
        space(10);
        TextView t = new TextView(this);
        t.setText(label + "   가로 " + prefs.offsetX(editScreen, group)
                + ",  세로 " + prefs.offsetY(editScreen, group));
        t.setTextColor(TXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        root.addView(t);

        LinearLayout l = row();
        l.addView(nudge("◀", group, -4, 0));
        l.addView(nudge("▶", group, 4, 0));
        l.addView(nudge("▲", group, 0, -4));
        l.addView(nudge("▼", group, 0, 4));
        root.addView(l);
    }

    private Button nudge(String label, final String group, final int dx, final int dy) {
        return btn(label, new View.OnClickListener() {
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

    private void refreshOverlay() {
        updatePreview();
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(OverlayService.ACTION_REFRESH);
        try { startService(i); } catch (Exception ignored) {}
    }

    // ── 자동 시트 ───────────────────────────────────────────────────────────

    private void autoSection() {
        section("자동 시트 (외기 온도)");
        check("자동 시트 켜기", prefs.autoOn(), new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                prefs.setAutoOn(v);
                syncService();
            }
        });
        hint("시동을 걸 때 외기 온도를 한 번 보고 켭니다. 온도가 늦게 들어오면 기다렸다가(최대 5분) 판단합니다.\n"
           + "이미 켜진 좌석은 그대로 두고, 주행 중에는 다시 건드리지 않습니다. 위젯을 꺼도 동작합니다.");
        String last = prefs.autoLast();
        hint("최근 자동 동작: " + (last.length() == 0 ? "아직 없음" : last));

        stepper("추울 때 — 외기", " 이하", true);
        segment(new String[] { "열선 끔", "1단", "2단", "3단" }, new String[] { "0", "1", "2", "3" },
                String.valueOf(prefs.autoColdLevel()), new Pick() {
                    public void on(String v) { prefs.setAutoColdLevel(Integer.parseInt(v)); }
                });
        check("핸들 열선도 켜기", prefs.autoColdWheel(), new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) { prefs.setAutoColdWheel(v); }
        });

        stepper("더울 때 — 외기", " 이상", false);
        segment(new String[] { "통풍 끔", "1단", "2단", "3단" }, new String[] { "0", "1", "2", "3" },
                String.valueOf(prefs.autoHotLevel()), new Pick() {
                    public void on(String v) { prefs.setAutoHotLevel(Integer.parseInt(v)); }
                });

        check("조수석도 같이 (끄면 운전석만)", prefs.autoPassenger(), new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) { prefs.setAutoPassenger(v); }
        });
    }

    /** 기준 온도 한 줄: [이름]  [−]  5°C 이하  [+]. 추운 쪽은 더운 쪽보다 항상 낮게 둡니다. */
    private void stepper(String label, final String suffix, final boolean cold) {
        space(6);
        LinearLayout l = row();
        l.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText(label);
        name.setTextColor(TXT);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        l.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));

        final TextView value = new TextView(this);
        value.setTextColor(cold ? 0xFFFF7A6B : 0xFF5CC4FF);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        value.setTypeface(null, android.graphics.Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix);

        View.OnClickListener minus = new View.OnClickListener() {
            public void onClick(View v) { stepBy(cold, -1); value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix); }
        };
        View.OnClickListener plus = new View.OnClickListener() {
            public void onClick(View v) { stepBy(cold, 1); value.setText((cold ? prefs.autoColdC() : prefs.autoHotC()) + "°C" + suffix); }
        };
        l.addView(btn("−", minus));
        l.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        l.addView(btn("+", plus));
        root.addView(l);
    }

    private void stepBy(boolean cold, int d) {
        if (cold) prefs.setAutoColdC(Math.max(-20, Math.min(prefs.autoHotC() - 1, prefs.autoColdC() + d)));
        else      prefs.setAutoHotC(Math.min(40, Math.max(prefs.autoColdC() + 1, prefs.autoHotC() + d)));
    }

    /** 위젯·자동 시트 중 하나라도 켜져 있으면 서비스를 띄우고, 둘 다 꺼지면 내립니다. */
    private void syncService() {
        Intent i = new Intent(this, OverlayService.class);
        if (prefs.serviceNeeded()) { startService(i); refreshOverlay(); }
        else stopService(i);
    }

    // ── 미리보기 ────────────────────────────────────────────────────────────

    /** 오른쪽에 늘 떠 있는 미리보기: 줄인 헤드유닛 화면 + 아래에 화면 고르기. */
    private View previewBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(0xFF0A0E13);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = dp(12);
        bar.setPadding(p, p, p, p);

        screenTabs = new LinearLayout(this);
        screenTabs.setOrientation(LinearLayout.VERTICAL);
        bar.addView(screenTabs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        preview = new PreviewScreen(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, 0);
        bar.addView(preview, lp);
        return bar;
    }

    private void updatePreview() {
        if (preview == null) return;
        preview.show(prefs, editScreen);

        screenTabs.removeAllViews();
        TextView cap = new TextView(this);
        cap.setText("미리보기 · " + Theme.labelOf(prefs.theme()) + " 테마");
        cap.setTextColor(DIM);
        cap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        cap.setTypeface(null, android.graphics.Typeface.BOLD);
        cap.setPadding(dp(4), 0, 0, dp(6));
        screenTabs.addView(cap);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable tbg = new GradientDrawable();
        tbg.setColor(CARD);
        tbg.setCornerRadius(dp(9));
        tabs.setBackgroundDrawable(tbg);
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        screenTabs.addView(tabs);
        String[] ids = { Prefs.S_NAV, Prefs.S_CARPLAY, Prefs.S_AA, Prefs.S_OTHER };
        for (final String id : ids) {
            TextView t = new TextView(this);
            t.setText(screenLabel(id) + (prefs.showOn(id) ? "" : "  · 숨김"));
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            boolean sel = id.equals(editScreen);
            t.setTextColor(sel ? Color.WHITE : DIM);
            if (sel) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(ON);
                g.setStroke(dp(1), 0x4D2BB3FF);
                g.setCornerRadius(dp(7));
                t.setBackgroundDrawable(g);
            }
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(8), dp(4), dp(8));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { editScreen = id; render(); updatePreview(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            tabs.addView(t, lp);
        }
    }

    private static String screenLabel(String id) {
        if (Prefs.S_CARPLAY.equals(id)) return "카플레이";
        if (Prefs.S_AA.equals(id))      return "안드로이드 오토";
        if (Prefs.S_OTHER.equals(id))   return "그 외 앱";
        return "순정 내비";
    }

    /** 차량 값이 실제로 들어오는지 확인합니다. 실패하면 그 이유가 그대로 나옵니다. */
    private void testRead() {
        status.setText("읽는 중…");
        new Thread(new Runnable() {
            public void run() {
                final Api.Snapshot s = Api.read(true, true, true, true);
                ui.post(new Runnable() {
                    public void run() {
                        status.setText(s.diag);
                        status.setTextColor(s.error == null ? ACCENT : 0xFFFF9E8C);
                    }
                });
            }
        }).start();
    }
}
