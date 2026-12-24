package kr.danmuji.seatmini;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * 12V 배터리 잔량 표시: [배터리 그림] 82%
 * 잔량은 HMG-API battery12v.soc. 60% 이상 초록, 40~59% 주황, 40% 미만 빨강.
 * 크기는 «작게» 에서 92×34 칸이고 다른 크기는 시트 버튼과 같은 비율로 늘고 줄어듭니다.
 */
public class BatteryChip extends View {

    static final int GREEN = 0xFF3DDC84, AMBER = 0xFFFFB020, RED = 0xFFFF4D3D;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float unit = 1f, scale = 1f;
    private Theme theme = Theme.of(Theme.DARK);
    private int percent = -1;                  // -1: 아직 모름

    public BatteryChip(Context c) {
        super(c);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    /** size: Prefs 크기. 시트 버튼 폭(작게 84)에 맞춰 비율을 정합니다. */
    public BatteryChip setup(Theme t, int size, float unit) {
        this.theme = t; this.unit = unit;
        this.scale = size == Prefs.XSMALL ? 66f / 84f : size == Prefs.MEDIUM ? 100f / 84f
                   : size == Prefs.LARGE ? 124f / 84f : 1f;
        requestLayout(); invalidate();
        return this;
    }

    public void setPercent(int p) {
        if (p == percent) return;
        percent = p;
        invalidate();
    }

    public int getPercent() { return percent; }

    private float u(float v) { return v * unit * scale; }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Math.round(u(92)), Math.round(u(34)));
    }

    static int colorOf(int p) { return p >= 60 ? GREEN : p >= 40 ? AMBER : RED; }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        boolean light = Theme.LIGHT.equals(theme.id);
        int fg = light ? 0xFF1E2630 : 0xFFFFFFFF;
        int outline = light ? 0xFF5A6878 : 0xFFC9D2DC;

        // 바탕 (테마 패널색; 미니멀은 버튼 꺼짐색)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(theme.panel != 0 ? theme.panel : theme.offBg);
        rect.set(0, 0, w, h);
        c.drawRoundRect(rect, u(10), u(10), paint);
        int border = theme.panelBorder != 0 ? theme.panelBorder : theme.offBorder;
        if (border != 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, unit));
            paint.setColor(border);
            rect.inset(0.5f, 0.5f);
            c.drawRoundRect(rect, u(10), u(10), paint);
        }

        // 배터리 몸통
        float bx = u(9), by = u(10), bw = u(30), bh = u(14);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(u(2));
        paint.setColor(outline);
        rect.set(bx, by, bx + bw, by + bh);
        c.drawRoundRect(rect, u(3), u(3), paint);
        // 꼭지
        paint.setStyle(Paint.Style.FILL);
        rect.set(bx + bw + u(1), by + u(4), bx + bw + u(3.5f), by + bh - u(4));
        c.drawRoundRect(rect, u(1), u(1), paint);
        // 채움
        if (percent >= 0) {
            float inner = bw - u(6);
            float fw = Math.max(u(2), inner * Math.min(100, percent) / 100f);
            paint.setColor(colorOf(percent));
            rect.set(bx + u(3), by + u(3), bx + u(3) + fw, by + bh - u(3));
            c.drawRoundRect(rect, u(1.5f), u(1.5f), paint);
        }

        // 숫자
        paint.setColor(percent >= 0 ? fg : (fg & 0x00FFFFFF) | 0x80000000);
        paint.setTextSize(u(15));
        paint.setTextAlign(Paint.Align.LEFT);
        String s = percent >= 0 ? percent + "%" : "--%";
        Paint.FontMetrics fm = paint.getFontMetrics();
        c.drawText(s, u(49), h / 2f - (fm.ascent + fm.descent) / 2f, paint);
    }
}
