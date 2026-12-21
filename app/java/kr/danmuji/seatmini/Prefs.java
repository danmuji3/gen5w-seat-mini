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
    public static final int SMALL = 0, MEDIUM = 1, LARGE = 2;

    private final SharedPreferences p;

    public Prefs(Context c) {
        p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ── 보이기 ──────────────────────────────────────────────────────────────
    public boolean enabled()           { return p.getBoolean("enabled", true); }
    public void setEnabled(boolean v)  { p.edit().putBoolean("enabled", v).apply(); }

    public boolean showPassenger()          { return p.getBoolean("passenger", true); }
    public void setShowPassenger(boolean v) { p.edit().putBoolean("passenger", v).apply(); }

    public boolean showWheel()          { return p.getBoolean("wheel", true); }
    public void setShowWheel(boolean v) { p.edit().putBoolean("wheel", v).apply(); }

    public boolean showLabels()          { return p.getBoolean("labels", true); }
    public void setShowLabels(boolean v) { p.edit().putBoolean("labels", v).apply(); }

    /** 참이면 위가 열선, 아래가 통풍. 거짓이면 뒤집습니다. */
    public boolean heatFirst()          { return p.getBoolean("heat_first", true); }
    public void setHeatFirst(boolean v) { p.edit().putBoolean("heat_first", v).apply(); }

    /** 지도 화면에서만 보이기. 끄면 어느 화면에서나 떠 있습니다. */
    public boolean mapOnly()          { return p.getBoolean("map_only", false); }
    public void setMapOnly(boolean v) { p.edit().putBoolean("map_only", v).apply(); }

    // ── 모양 ────────────────────────────────────────────────────────────────
    public String theme()            { return p.getString("theme", Theme.DARK); }
    public void setTheme(String v)   { p.edit().putString("theme", v).apply(); }

    public int size()                { return p.getInt("size", MEDIUM); }
    public void setSize(int v)       { p.edit().putInt("size", v).apply(); }

    public String layout()           { return p.getString("layout", L_SPLIT); }
    public void setLayout(String v)  { p.edit().putString("layout", v).apply(); }

    /** 주간·야간: "dark" 항상 어둡게, "light" 항상 밝게, "auto" 차 설정 따라가기. */
    public String dayNight()           { return p.getString("daynight", "dark"); }
    public void setDayNight(String v)  { p.edit().putString("daynight", v).apply(); }

    // ── 위치 (화면별 · 묶음별) ──────────────────────────────────────────────
    // group: "L" 왼쪽 묶음 / "R" 오른쪽 묶음 / "U" 통합 한 덩어리
    private static String key(String screen, String group, String axis) {
        return "off_" + screen + "_" + group + "_" + axis;
    }

    public int offsetX(String screen, String group) { return p.getInt(key(screen, group, "x"), 0); }
    public int offsetY(String screen, String group) { return p.getInt(key(screen, group, "y"), 0); }

    public void setOffset(String screen, String group, int x, int y) {
        p.edit().putInt(key(screen, group, "x"), x)
                .putInt(key(screen, group, "y"), y).apply();
    }

    public void nudge(String screen, String group, int dx, int dy) {
        setOffset(screen, group, offsetX(screen, group) + dx, offsetY(screen, group) + dy);
    }

    public void resetOffsets(String screen) {
        SharedPreferences.Editor e = p.edit();
        for (String g : new String[] { "L", "R", "U" }) {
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

    // ── 진단 ────────────────────────────────────────────────────────────────
    /** 첫 설치 뒤 차에서 확인할 때 쓰는 표시. 값이 들어오는지·화면이 뭘로 잡히는지 보여 줍니다. */
    public boolean diagnostic()          { return p.getBoolean("diag", true); }
    public void setDiagnostic(boolean v) { p.edit().putBoolean("diag", v).apply(); }
}
