package kr.danmuji.seatmini;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * 크기 단위. 화면 짧은 쪽(1920×720 헤드유닛이면 높이 720)을 720 칸으로 봅니다.
 *
 * dp 로 정하면 헤드유닛 화면 밀도만큼 커져서, 같은 «작게» 라도 차에서는 더 크게 나왔습니다.
 * 이 단위로 정하면 1920×720 화면에서 1칸 = 1픽셀이라 실제 크기가 숫자 그대로 나옵니다.
 */
public final class Units {
    public static final float BASE = 720f;

    private Units() {}

    public static float screen(Context c) {
        DisplayMetrics m = new DisplayMetrics();
        try {
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            wm.getDefaultDisplay().getRealMetrics(m);
        } catch (Exception e) {
            m = c.getResources().getDisplayMetrics();
        }
        int shortSide = Math.min(m.widthPixels, m.heightPixels);
        return shortSide > 0 ? shortSide / BASE : 1f;
    }
}
