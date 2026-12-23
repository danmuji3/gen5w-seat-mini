package kr.danmuji.seatmini;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * 버튼 하나. 꺼지면 어두운 회색, 켜지면 배경을 색으로 채웁니다.
 * 단계는 아래쪽 막대 세 칸으로 보여 줍니다.
 */
public class SeatButton extends View {

    public static final int FN_HEAT = Api.HEAT, FN_VENT = Api.VENT, FN_WHEEL = 9;

    /** 크기 세 단계의 치수 (dp). */
    public static final class Dim {
        public final int w, h, icon, bar, barH, pad;
        public final float label, sub;
        Dim(int w, int h, int icon, float label, float sub, int bar, int barH, int pad) {
            this.w = w; this.h = h; this.icon = icon; this.label = label;
            this.sub = sub; this.bar = bar; this.barH = barH; this.pad = pad;
        }
        public static Dim of(int size) {
            // 단위는 «화면 높이 720 = 720» 입니다 (Units). 작게 = climate-mini 시트 버튼과 같은 84×66.
            if (size == Prefs.XSMALL) return new Dim(66,  52, 17, 8.5f,  7f,   10, 3, 4);   // 아주 작게 (작게의 약 80%)
            if (size == Prefs.SMALL)  return new Dim(84,  66, 22, 10.5f, 8.5f, 12, 3, 5);
            if (size == Prefs.LARGE)  return new Dim(124, 98, 34, 14f,   11f,  19, 5, 8);
            return new Dim(100, 80, 27, 12f, 9.5f, 15, 4, 6);
        }
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect  = new RectF();

    private Theme theme = Theme.of(Theme.DARK);
    private Dim dim = Dim.of(Prefs.MEDIUM);
    private float unit = 1f;           // 화면 높이 720 기준 한 칸 (Units)

    private int function = FN_HEAT;
    private int level;                 // 0~steps
    private int steps = 3;             // 막대 칸 수 (뒷좌석 열선은 2단)
    private boolean on;                // 핸들 열선은 level 없이 이 값만 씁니다
    private boolean wide;              // 핸들 열선처럼 가로로 긴 버튼
    private boolean showSeat = true;   // 좌상단 좌석 뱃지
    private boolean showLabel = true;
    private String seatName = "", fnName = "";

    public SeatButton(Context c) {
        super(c);
        unit = Units.screen(c);
        setClickable(true);
        // 흐림(발광)과 그라데이션이 구형 유닛에서 안전하게 나오도록 소프트웨어로 그립니다
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
    }

    // ── 설정 ────────────────────────────────────────────────────────────────

    public SeatButton setup(int function, String seatName, String fnName, boolean wide) {
        this.function = function; this.seatName = seatName;
        this.fnName = fnName; this.wide = wide;
        this.showSeat = function != FN_WHEEL;
        return this;
    }

    public void apply(Theme t, Dim d, boolean labels) {
        this.theme = t; this.dim = d; this.showLabel = labels;
        requestLayout();
        invalidate();
    }

    public void setLevel(int level) {
        if (this.level == level && this.on == (level > 0)) return;
        this.level = level; this.on = level > 0;
        invalidate();
    }

    public void setOn(boolean on) {
        if (this.on == on) return;
        this.on = on; this.level = on ? 3 : 0;
        invalidate();
    }

    public int getLevel() { return level; }

    /** 막대 칸 수. 뒷좌석처럼 약·강 두 단계뿐인 좌석은 2. */
    public SeatButton setSteps(int n) { steps = n; invalidate(); return this; }
    public int getSteps() { return steps; }
    public boolean isOn()  { return on; }
    public int getFunction() { return function; }

    /** 미리보기처럼 실제 화면보다 작게 그릴 때 씁니다. */
    public SeatButton setUnit(float u) { this.unit = u; requestLayout(); invalidate(); return this; }

    private float dp(float v) { return v * unit; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = Math.round(dp(wide ? dim.w * 2 + dim.pad : dim.w));
        int h = Math.round(dp(wide ? dim.h * 0.72f : dim.h));
        setMeasuredDimension(w, h);
    }

    // ── 그리기 ──────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float r = dp(theme.radiusDp);
        float inset = dp(1.5f);
        rect.set(inset, inset, w - inset, h - inset);

        int fg = on ? theme.onText : theme.offText;

        // 배경
        paint.setShader(null);
        paint.setShadowLayer(0, 0, 0, 0);
        paint.setStyle(Paint.Style.FILL);
        if (on) {
            int c1 = function == FN_VENT ? theme.vent1 : theme.heat1;
            int c2 = function == FN_VENT ? theme.vent2 : theme.heat2;
            if (theme.glow > 0f) {
                paint.setColor(c1);
                paint.setShadowLayer(dp(7f * theme.glow), 0, dp(2f), withAlpha(c1, 0x66));
                c.drawRoundRect(rect, r, r, paint);
                paint.setShadowLayer(0, 0, 0, 0);
            }
            paint.setShader(new LinearGradient(0, 0, w * 0.35f, h, c1, c2, Shader.TileMode.CLAMP));
            c.drawRoundRect(rect, r, r, paint);
            paint.setShader(null);
        } else {
            paint.setColor(theme.offBg);
            c.drawRoundRect(rect, r, r, paint);
        }

        // 테두리
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(on ? 0x4DFFFFFF : theme.offBorder);
        c.drawRoundRect(rect, r, r, paint);

        // 눌린 느낌
        if (isPressed()) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x26FFFFFF);
            c.drawRoundRect(rect, r, r, paint);
        }

        paint.setColor(fg);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        float iconSize = dp(dim.icon);
        boolean bars = function != FN_WHEEL;
        float labelH = showLabel ? dp(dim.label + (fnName.length() > 0 && !wide ? dim.sub : 0) + 4) : 0;
        float barsH  = bars ? dp(dim.barH + 6) : 0;

        if (wide) {
            // 가로로 긴 버튼: 아이콘과 글자를 나란히
            float cx = dp(dim.pad) + iconSize / 2f + dp(4);
            drawIcon(c, cx, h / 2f, iconSize);
            if (showLabel) {
                text.setColor(fg);
                text.setTextAlign(Paint.Align.LEFT);
                text.setTextSize(dp(dim.label));
                c.drawText(seatName, cx + iconSize / 2f + dp(9), h / 2f + dp(dim.label) * 0.36f, text);
                text.setTextAlign(Paint.Align.CENTER);
            }
            return;
        }

        float block = iconSize + labelH + barsH;
        float top = (h - block) / 2f;

        drawIcon(c, w / 2f, top + iconSize / 2f, iconSize);

        if (showSeat) {
            float bs = dp(dim.icon * 0.54f);
            paint.setColor(withAlpha(fg, 0x9E));
            Icons.drawSeat(c, dp(dim.pad) + bs / 2f, dp(dim.pad) + bs / 2f, bs, paint);
            paint.setColor(fg);
        }

        float y = top + iconSize;
        if (showLabel) {
            text.setColor(fg);
            text.setTextSize(dp(dim.label));
            y += dp(dim.label) + dp(2);
            c.drawText(seatName, w / 2f, y, text);
            if (fnName.length() > 0) {
                text.setColor(withAlpha(fg, on ? 0xC0 : 0xB0));
                text.setTextSize(dp(dim.sub));
                y += dp(dim.sub) + dp(1);
                c.drawText(fnName, w / 2f, y, text);
            }
            y += dp(3);
        }

        if (bars) drawBars(c, w / 2f, y + dp(dim.barH));
    }

    private void drawIcon(Canvas c, float cx, float cy, float size) {
        if (function == FN_WHEEL)      Icons.drawWheel(c, cx, cy, size, paint);
        else if (function == FN_VENT)  Icons.drawSnowflake(c, cx, cy, size, paint);
        else                           Icons.drawFlame(c, cx, cy, size, paint);
    }

    private void drawBars(Canvas c, float cx, float y) {
        float bw = dp(dim.bar), bh = dp(dim.barH), gap = dp(3);
        float total = bw * steps + gap * (steps - 1);
        float x = cx - total / 2f;
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < steps; i++) {
            boolean filled = i < level;
            paint.setShadowLayer(0, 0, 0, 0);
            if (filled) {
                paint.setColor(on ? 0xFFFFFFFF : theme.offText);
                if (on && theme.glow > 0f) {
                    paint.setShadowLayer(dp(3f * theme.glow), 0, 0, 0xA6FFFFFF);
                }
            } else {
                paint.setColor(on ? 0x40FFFFFF : 0x26FFFFFF);
            }
            rect.set(x, y - bh, x + bw, y);
            c.drawRoundRect(rect, bh / 2f, bh / 2f, paint);
            x += bw + gap;
        }
        paint.setShadowLayer(0, 0, 0, 0);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
