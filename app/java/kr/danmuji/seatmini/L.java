package kr.danmuji.seatmini;

import java.util.Locale;

/**
 * 화면 문구 언어. 헤드유닛 언어가 한국어면 한국어, 아니면 영어.
 * (문구가 대부분 코드에서 만들어져 strings.xml 대신 이렇게 짝으로 둡니다.)
 */
public final class L {
    private L() {}
    public static boolean ko() { return "ko".equals(Locale.getDefault().getLanguage()); }
    public static String t(String ko, String en) { return ko() ? ko : en; }
}
