package kr.danmuji.seatmini;

/**
 * 테마. 열선은 붉은 계열, 통풍은 푸른 계열이라는 규칙은 어느 테마에서나 지킵니다.
 * 테마가 바꾸는 것은 패널 배경, 꺼짐 상태 색, 모서리, 발광 세기입니다.
 */
public final class Theme {
    public static final String DARK = "dark", OEM = "oem", LIGHT = "light", MINIMAL = "minimal";

    public static final String[] ALL    = { DARK, OEM, LIGHT, MINIMAL };
    private static final String[] LABELS_KO = { "다크", "순정풍", "라이트", "미니멀" };
    private static final String[] LABELS_EN = { "Dark", "OEM", "Light", "Minimal" };
    public static String[] labels() { return L.ko() ? LABELS_KO : LABELS_EN; }

    public final String id;
    public final int panel;        // 패널 배경
    public final int panelBorder;
    public final int offBg, offBorder, offText;
    public final int heat1, heat2, vent1, vent2;
    public final int onText;       // 켜졌을 때 글자·아이콘
    public final int radiusDp;     // 버튼 모서리
    public final float glow;       // 바깥 발광 세기 (0 이면 없음)

    private Theme(String id, int panel, int panelBorder, int offBg, int offBorder, int offText,
                  int heat1, int heat2, int vent1, int vent2, int onText, int radiusDp, float glow) {
        this.id = id; this.panel = panel; this.panelBorder = panelBorder;
        this.offBg = offBg; this.offBorder = offBorder; this.offText = offText;
        this.heat1 = heat1; this.heat2 = heat2; this.vent1 = vent1; this.vent2 = vent2;
        this.onText = onText; this.radiusDp = radiusDp; this.glow = glow;
    }

    private static final int H1 = 0xFFFF4D3D, H2 = 0xFFD81F10;   // 열선
    private static final int V1 = 0xFF2BB3FF, V2 = 0xFF0066D6;   // 통풍
    private static final int WHITE = 0xFFFFFFFF;

    public static Theme of(String id) {
        if (OEM.equals(id))
            return new Theme(OEM, 0xE60E1419, 0x14FFFFFF, 0xFF1C2430, 0xFF37455A, 0xFF93A2B5,
                    0xFFE04637, 0xFFAE2316, 0xFF2E8FD8, 0xFF145FA8, WHITE, 6, 0f);
        if (LIGHT.equals(id))
            return new Theme(LIGHT, 0xDBFFFFFF, 0x14000000, 0xFFEDF1F6, 0xFFC2CEDC, 0xFF5A6878,
                    H1, H2, V1, V2, WHITE, 12, 0.6f);
        if (MINIMAL.equals(id))
            return new Theme(MINIMAL, 0x00000000, 0x00000000, 0xA60E1319, 0x1FFFFFFF, 0xFF9BAABB,
                    H1, H2, V1, V2, WHITE, 12, 0.8f);
        return new Theme(DARK, 0xCC11161C, 0x1FFFFFFF, 0xFF1E242C, 0xFF3C4552, 0xFF8894A3,
                H1, H2, V1, V2, WHITE, 12, 1f);
    }

    /** 야간 모드로 쓸 때의 테마. 라이트만 다크로 바꾸고 나머지는 그대로입니다. */
    public static Theme night(String id) {
        return of(LIGHT.equals(id) ? DARK : id);
    }

    /** 지금 써야 할 테마. 주간·야간 설정과 차 설정을 따릅니다. */
    public static Theme current(android.content.Context c, Prefs prefs) {
        return isNight(c, prefs) ? night(prefs.theme()) : of(prefs.theme());
    }

    public static boolean isNight(android.content.Context c, Prefs prefs) {
        String mode = prefs.dayNight();
        if ("light".equals(mode)) return false;
        if ("dark".equals(mode))  return true;
        int ui = c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return ui != android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }

    public static String labelOf(String id) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(id)) return labels()[i];
        return labels()[0];
    }
}
