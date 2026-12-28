package kr.danmuji.seatmini;

import android.content.Context;
import android.content.SharedPreferences;

/** 설정 저장. 위치는 «앞에 떠 있는 화면» 마다 따로 기억합니다. */
public final class Prefs {
    private static final String FILE = "seatmini";

    // 배치 프리셋
    public static final String L_SPLIT = "split";   // 좌우 분리
    public static final String L_BL    = "bl";      // 통합 · 좌하단
    public static final String L_BR    = "br";      // 통합 · 우하단
    public static final String L_BC    = "bc";      // 통합 · 하단중앙

    // 화면 종류 (위치를 따로 기억하는 단위)
    public static final String S_NAV = "nav", S_CARPLAY = "carplay", S_AA = "aa", S_OTHER = "other";

    // 크기
    public static final int SMALL = 0, MEDIUM = 1, LARGE = 2, XSMALL = 3;   // 저장값이라 번호는 그대로 둡니다

    private final SharedPreferences p;

    public Prefs(Context c) {
        p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ── 보이기 ──────────────────────────────────────────────────────────────
    public boolean enabled()           { return p.getBoolean("enabled", true); }
    public void setEnabled(boolean v)  { p.edit().putBoolean("enabled", v).apply(); }

    // 버튼 하나하나 켜고 끄기. 조수석은 예전 «조수석 묶음» 설정값을 처음 값으로 이어받습니다.
    public boolean showDriverHeat()          { return p.getBoolean("btn_dh", true); }
    public void setShowDriverHeat(boolean v) { p.edit().putBoolean("btn_dh", v).apply(); }

    public boolean showDriverVent()          { return p.getBoolean("btn_dv", true); }
    public void setShowDriverVent(boolean v) { p.edit().putBoolean("btn_dv", v).apply(); }

    public boolean showPassHeat()          { return p.getBoolean("btn_ph", p.getBoolean("passenger", true)); }
    public void setShowPassHeat(boolean v) { p.edit().putBoolean("btn_ph", v).apply(); }

    public boolean showPassVent()          { return p.getBoolean("btn_pv", p.getBoolean("passenger", true)); }
    public void setShowPassVent(boolean v) { p.edit().putBoolean("btn_pv", v).apply(); }

    // 뒷좌석 열선은 자주 안 쓰니 처음에는 꺼 둡니다.
    public boolean showRearLeft()          { return p.getBoolean("btn_rl", false); }
    public void setShowRearLeft(boolean v) { p.edit().putBoolean("btn_rl", v).apply(); }

    public boolean showRearRight()          { return p.getBoolean("btn_rr", false); }
    public void setShowRearRight(boolean v) { p.edit().putBoolean("btn_rr", v).apply(); }

    /** 왼쪽 묶음(운전석 쪽)에 들어갈 버튼이 있는지. */
    public boolean anyLeft() { return showDriverHeat() || showDriverVent() || showWheel() || showRearLeft(); }
    /** 오른쪽 묶음(조수석 쪽)에 들어갈 버튼이 있는지. */
    public boolean anyRight() { return anyPassenger() || showRearRight(); }

    /** 12V 배터리 잔량 표시 (늘 떠 있음). 처음에는 꺼짐. */
    public boolean showBattery()          { return p.getBoolean("battery", false); }
    public void setShowBattery(boolean v) { p.edit().putBoolean("battery", v).apply(); }

    /** 조수석 버튼이 하나라도 있으면 조수석 상태를 읽습니다. */
    public boolean anyPassenger() { return showPassHeat() || showPassVent(); }

    public boolean showWheel()          { return p.getBoolean("wheel", true); }
    public void setShowWheel(boolean v) { p.edit().putBoolean("wheel", v).apply(); }

    /** 이 화면에서 보일지. 기본은 순정 내비·카플레이·안드로이드 오토만 보이고 그 외 앱에서는 숨깁니다. */
    public boolean showOn(String screen) {
        return p.getBoolean("vis_" + screen, !S_OTHER.equals(screen));
    }
    public void setShowOn(String screen, boolean v) { p.edit().putBoolean("vis_" + screen, v).apply(); }

    public boolean showLabels()          { return p.getBoolean("labels", true); }
    public void setShowLabels(boolean v) { p.edit().putBoolean("labels", v).apply(); }

    /** 참이면 위가 열선, 아래가 통풍. 거짓이면 뒤집습니다. */
    public boolean heatFirst()          { return p.getBoolean("heat_first", true); }
    public void setHeatFirst(boolean v) { p.edit().putBoolean("heat_first", v).apply(); }

    // ── 모양 ────────────────────────────────────────────────────────────────
    /** 없어진 테마(네온·모노)를 골라 뒀으면 다크로 봅니다. */
    public String theme() {
        String t = p.getString("theme", Theme.DARK);
        for (String id : Theme.ALL) if (id.equals(t)) return t;
        return Theme.DARK;
    }
    public void setTheme(String v)   { p.edit().putString("theme", v).apply(); }

    public int size()                { return p.getInt("size", MEDIUM); }
    public void setSize(int v)       { p.edit().putInt("size", v).apply(); }

    /** 묶음 안 버튼 방향: "v" 세로로 쌓기, "h" 가로로 늘어놓기. */
    public boolean horizontal()          { return "h".equals(p.getString("orient", "v")); }
    public void setHorizontal(boolean v) { p.edit().putString("orient", v ? "h" : "v").apply(); }

    public String layout()           { return p.getString("layout", L_SPLIT); }
    public void setLayout(String v)  { p.edit().putString("layout", v).apply(); }

    /** 주간·야간: "dark" 항상 어둡게, "light" 항상 밝게, "auto" 차 설정 따라가기. */
    public String dayNight()           { return p.getString("daynight", "dark"); }
    public void setDayNight(String v)  { p.edit().putString("daynight", v).apply(); }

    // ── 위치 (화면별 · 묶음별) ──────────────────────────────────────────────
    // group: "L" 왼쪽 묶음 / "R" 오른쪽 묶음 / "U" 통합 한 덩어리
    // 값은 Units 칸 (1920×720 화면에서 1칸 = 1픽셀). 붙은 가장자리에서 안쪽으로 셉니다.
    private static String key(String screen, String group, String axis) {
        return "off_" + screen + "_" + group + "_" + axis;
    }

    // 12V 배터리 묶음("B")은 처음에 왼쪽 위, 순정 내비 왼쪽 버튼 줄 오른쪽에 둡니다
    public int offsetX(String screen, String group) { return p.getInt(key(screen, group, "x"), "B".equals(group) ? 110 : 0); }
    public int offsetY(String screen, String group) { return p.getInt(key(screen, group, "y"), 0); }

    public void setOffset(String screen, String group, int x, int y) {
        // 위치는 바로 기록합니다 (옮기자마자 시동을 꺼도 남도록). 값 두 개라 금방 끝납니다.
        p.edit().putInt(key(screen, group, "x"), x)
                .putInt(key(screen, group, "y"), y).commit();
    }

    public void nudge(String screen, String group, int dx, int dy) {
        setOffset(screen, group, offsetX(screen, group) + dx, offsetY(screen, group) + dy);
    }

    public void resetOffsets(String screen) {
        SharedPreferences.Editor e = p.edit();
        for (String g : new String[] { "L", "R", "U", "B" }) {
            e.remove(key(screen, g, "x")).remove(key(screen, g, "y"));
        }
        e.apply();
    }

    public void resetAllOffsets() {
        for (String s : new String[] { S_NAV, S_CARPLAY, S_AA, S_OTHER }) resetOffsets(s);
    }


    // ── 화면 알아보기 ───────────────────────────────────────────────────────
    /** 앞에 떠 있는 앱 이름(패키지)을 어떤 화면으로 볼지. 차에서 직접 지정할 수 있습니다. */
    public String screenOf(String pkg, String fallback) {
        return p.getString("pkg_" + pkg, fallback);
    }

    public void assignScreen(String pkg, String screen) {
        p.edit().putString("pkg_" + pkg, screen).apply();
    }

    public void clearScreenAssignments() {
        SharedPreferences.Editor e = p.edit();
        for (String k : p.getAll().keySet()) if (k.startsWith("pkg_")) e.remove(k);
        e.apply();
    }

    // ── 자동 시트 (외기 온도) ───────────────────────────────────────────────
    // 단계: 0 끔, 1~3 단. 기본은 꺼짐 — 켜야 동작합니다.
    public boolean autoOn()          { return p.getBoolean("auto_on", false); }
    public void setAutoOn(boolean v) { p.edit().putBoolean("auto_on", v).apply(); }

    public int autoColdC()            { return p.getInt("auto_cold_c", 5); }
    public void setAutoColdC(int v)   { p.edit().putInt("auto_cold_c", v).apply(); }
    public int autoColdLevel()          { return p.getInt("auto_cold_lv", 2); }
    public void setAutoColdLevel(int v) { p.edit().putInt("auto_cold_lv", v).apply(); }
    public boolean autoColdWheel()          { return p.getBoolean("auto_cold_wheel", true); }
    public void setAutoColdWheel(boolean v) { p.edit().putBoolean("auto_cold_wheel", v).apply(); }

    public int autoHotC()             { return p.getInt("auto_hot_c", 28); }
    public void setAutoHotC(int v)    { p.edit().putInt("auto_hot_c", v).apply(); }
    public int autoHotLevel()           { return p.getInt("auto_hot_lv", 2); }
    public void setAutoHotLevel(int v)  { p.edit().putInt("auto_hot_lv", v).apply(); }

    public boolean autoPassenger()          { return p.getBoolean("auto_pass", false); }
    public void setAutoPassenger(boolean v) { p.edit().putBoolean("auto_pass", v).apply(); }

    /** 최근 자동 동작 한 줄 (설정 화면에 보여 줌). */
    public String autoLast()          { return p.getString("auto_last", ""); }
    public void setAutoLast(String v) { p.edit().putString("auto_last", v).apply(); }

    /** 위젯이나 자동 시트 중 하나라도 켜져 있으면 서비스가 떠 있어야 합니다. */
    public boolean serviceNeeded() { return enabled() || autoOn() || SeatTimer.anyOn(this); }

    // ── 자동 단계 낮추기 (타이머) ───────────────────────────────────────────
    public boolean timer32On()          { return p.getBoolean("t32_on", true); }
    public void setTimer32On(boolean v) { p.edit().putBoolean("t32_on", v).apply(); }
    public int timer32Min()             { return p.getInt("t32_min", 20); }
    public void setTimer32Min(int v)    { p.edit().putInt("t32_min", v).apply(); }

    public boolean timer21On()          { return p.getBoolean("t21_on", false); }
    public void setTimer21On(boolean v) { p.edit().putBoolean("t21_on", v).apply(); }
    public int timer21Min()             { return p.getInt("t21_min", 20); }
    public void setTimer21Min(int v)    { p.edit().putInt("t21_min", v).apply(); }

    public boolean wheelOffOn()          { return p.getBoolean("woff_on", true); }
    public void setWheelOffOn(boolean v) { p.edit().putBoolean("woff_on", v).apply(); }
    public int wheelOffMin()             { return p.getInt("woff_min", 10); }
    public void setWheelOffMin(int v)    { p.edit().putInt("woff_min", v).apply(); }

    // ── 진단 ────────────────────────────────────────────────────────────────
    /** 첫 설치 뒤 차에서 확인할 때 쓰는 표시. 값이 들어오는지·화면이 뭘로 잡히는지 보여 줍니다. */
    public boolean diagnostic()          { return p.getBoolean("diag", false); }
    public void setDiagnostic(boolean v) { p.edit().putBoolean("diag", v).apply(); }
}
