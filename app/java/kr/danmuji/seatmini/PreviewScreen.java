package kr.danmuji.seatmini;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/**
 * 설정 화면 아래의 미리보기. 1920×720 헤드유닛 화면을 줄여서 그리고,
 * 그 위에 위젯과 같은 코드(PanelFactory)로 만든 패널을 같은 규칙으로 올립니다.
 * 지도·카플레이 화면은 자리를 가늠하기 위한 그림일 뿐 실제 화면이 아닙니다.
 */
public class PreviewScreen extends ViewGroup {

    private static final float W = 1920f, H = 720f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private String screen = Prefs.S_NAV;
    private boolean night = true;
    private boolean hidden, off;
    private Prefs prefs;

    public PreviewScreen(Context c) {
        super(c);
        setWillNotDraw(false);
    }

    /** 설정대로 다시 그립니다. 크기가 정해지기 전이면 정해진 뒤에 그립니다. */
    public void show(Prefs prefs, String screen) {
        this.prefs = prefs;
        this.screen = screen;
        rebuild();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (h != oh) post(new Runnable() { public void run() { rebuild(); } });
    }

    private void rebuild() {
        removeAllViews();
        if (prefs == null || getHeight() <= 0) { invalidate(); return; }
        night = Theme.isNight(getContext(), prefs);

        float u = getHeight() / H;
        Theme theme = Theme.current(getContext(), prefs);
        PanelFactory.Built b = PanelFactory.build(getContext(), prefs, theme, u, false);

        // 켜진 모양이 어떤지 보이도록 몇 개는 켠 상태로 둡니다
        if (b.driverHeat != null) b.driverHeat.setLevel(2);
        if (b.passVent   != null) b.passVent.setLevel(1);
        if (b.wheel      != null) b.wheel.setOn(true);
        if (b.battery    != null) b.battery.setPercent(82);

        off = !prefs.enabled();
        hidden = off || !prefs.showOn(screen);
        for (PanelFactory.Panel p : b.panels) {
            if (hidden) break;                       // 이 화면에서는 숨김
            p.view.setTag(p);
            addView(p.view, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        }
        requestLayout();
        invalidate();
    }

    // ── 크기 · 배치 ─────────────────────────────────────────────────────────

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int maxW = MeasureSpec.getSize(wSpec), maxH = MeasureSpec.getSize(hSpec);
        int w = maxW, h = Math.round(maxW * H / W);
        if (MeasureSpec.getMode(hSpec) != MeasureSpec.UNSPECIFIED && h > maxH) {
            h = maxH;
            w = Math.round(maxH * W / H);
        }
        int any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(any, any);
        setMeasuredDimension(w, h);
    }

    /** 위젯 창(WindowManager)과 같은 규칙: 붙은 가장자리에서 안쪽으로 x, y 만큼. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        float u = h / H;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            Object tag = v.getTag();
            if (!(tag instanceof PanelFactory.Panel) || prefs == null) continue;
            PanelFactory.Panel p = (PanelFactory.Panel) tag;
            int x = Math.round((PanelFactory.MARGIN + prefs.offsetX(screen, p.group)) * u);
            int y = Math.round((PanelFactory.MARGIN + prefs.offsetY(screen, p.group)) * u);
            int cw = v.getMeasuredWidth(), ch = v.getMeasuredHeight();

            int hg = p.gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            int left = hg == Gravity.RIGHT ? w - cw - x
                     : hg == Gravity.CENTER_HORIZONTAL ? (w - cw) / 2 + x : x;
            int vg = p.gravity & Gravity.VERTICAL_GRAVITY_MASK;
            int top = vg == Gravity.BOTTOM ? h - ch - y
                    : vg == Gravity.CENTER_VERTICAL ? (h - ch) / 2 + y : y;
            v.layout(left, top, left + cw, top + ch);
        }
    }

    /** 미리보기 안의 버튼은 누르거나 끌리지 않습니다. */
    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }
    @Override public boolean onTouchEvent(MotionEvent e) { return true; }

    // ── 배경 그림 ───────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        float u = getHeight() / H;
        c.save();
        c.scale(u, u);                         // 여기서부터 1920×720 좌표로 그립니다
        path.reset();
        rect.set(0, 0, W, H);
        path.addRoundRect(rect, 18, 18, Path.Direction.CW);
        c.clipPath(path);

        if (Prefs.S_OTHER.equals(screen)) drawOther(c);
        else drawMap(c);

        if (Prefs.S_NAV.equals(screen))          drawNavChrome(c);
        else if (Prefs.S_CARPLAY.equals(screen)) drawDock(c, 150, true);
        else if (Prefs.S_AA.equals(screen))      drawDock(c, 120, false);

        if (hidden) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x99000000);
            c.drawRect(0, 0, W, H, paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(52);
            paint.setFakeBoldText(true);
            c.drawText(off ? L.t("위젯 꺼짐", "Widget off") : L.t("이 화면에서는 숨김", "Hidden on this screen"), W / 2, H / 2 + 18, paint);
            paint.setFakeBoldText(false);
        }

        c.restore();

        // 테두리 (화면 밖 베젤 느낌)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, 6 * u));
        paint.setColor(0xFF3A4350);
        rect.set(0, 0, getWidth(), getHeight());
        rect.inset(paint.getStrokeWidth() / 2, paint.getStrokeWidth() / 2);
        c.drawRoundRect(rect, 18 * u, 18 * u, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawMap(Canvas c) {
        int bg    = night ? 0xFF161C23 : 0xFFE8ECE4;
        int block = night ? 0xFF1C2630 : 0xFFD3E4C4;
        int road  = night ? 0xFF2D3946 : 0xFFFFFFFF;
        int route = 0xFF3D8BFF;
        paint.setStyle(Paint.Style.FILL);
        c.drawColor(bg);
        paint.setColor(block);
        c.drawRoundRect(new RectF(1080, 80, 1760, 600), 120, 120, paint);
        c.drawRoundRect(new RectF(300, 40, 760, 300), 80, 80, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(road);
        paint.setStrokeWidth(26);
        c.drawLine(0, 420, 1920, 360, paint);
        c.drawLine(560, 0, 700, 720, paint);
        c.drawLine(1300, 0, 1180, 720, paint);
        paint.setStrokeWidth(14);
        c.drawLine(0, 160, 1920, 220, paint);
        c.drawLine(0, 640, 1920, 600, paint);

        paint.setColor(route);
        paint.setStrokeWidth(18);
        path.reset();
        path.moveTo(960, 720);
        path.lineTo(960, 500);
        path.quadTo(960, 390, 1080, 386);
        path.lineTo(1920, 360);
        c.drawPath(path, paint);

        // 내 차 위치
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(960, 520, 40, paint);
        paint.setColor(0xFF19A7C7);
        path.reset();
        path.moveTo(960, 488); path.lineTo(986, 548); path.lineTo(960, 536); path.lineTo(934, 548);
        path.close();
        c.drawPath(path, paint);
    }

    /** 순정 내비: 왼쪽 세로 버튼 줄과 왼쪽 아래 메뉴. */
    private void drawNavChrome(Canvas c) {
        int btn = night ? 0xE62A323C : 0xE6F4F6F8;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(btn);
        for (int i = 0; i < 6; i++) {
            float top = 10 + i * 104;
            c.drawRoundRect(new RectF(8, top, 104, top + 92), 22, 22, paint);
        }
        c.drawRect(0, 636, 284, 720, paint);
        label(c, L.t("순정 내비", "Stock nav"), 1890, 50, Paint.Align.RIGHT);
    }

    /** 카플레이·안드로이드 오토: 운전석 쪽 세로 막대와 앱 아이콘. */
    private void drawDock(Canvas c, float width, boolean carplay) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(carplay ? 0xF2101318 : 0xF2202124);
        c.drawRect(0, 0, width, H, paint);
        int[] colors = carplay
                ? new int[] { 0xFF34C759, 0xFFFF3B30, 0xFF0A84FF, 0xFFFF9500 }
                : new int[] { 0xFF4285F4, 0xFF34A853, 0xFFFBBC05, 0xFFEA4335 };
        float r = width * 0.27f;
        for (int i = 0; i < colors.length; i++) {
            paint.setColor(colors[i]);
            float cy = 150 + i * 130;
            if (carplay) c.drawRoundRect(new RectF(width / 2 - r, cy - r, width / 2 + r, cy + r), r * 0.45f, r * 0.45f, paint);
            else c.drawCircle(width / 2, cy, r, paint);
        }
        paint.setColor(0xFFE6E6E6);
        paint.setTextSize(34);
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText("12:30", width / 2, 64, paint);
        label(c, carplay ? L.t("카플레이", "CarPlay") : L.t("안드로이드 오토", "Android Auto"), 1890, 50, Paint.Align.RIGHT);
    }

    private void drawOther(Canvas c) {
        c.drawColor(night ? 0xFF1A1E24 : 0xFFF1F3F5);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(night ? 0xFF262C34 : 0xFFDDE2E8);
        for (int i = 0; i < 4; i++) {
            c.drawRoundRect(new RectF(320 + i * 330, 220, 600 + i * 330, 500), 28, 28, paint);
        }
        label(c, L.t("그 외 앱", "Other apps"), 1890, 50, Paint.Align.RIGHT);
    }

    private void label(Canvas c, String s, float x, float y, Paint.Align align) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(align);
        paint.setTextSize(36);
        paint.setFakeBoldText(true);
        paint.setColor(night ? 0xB3FFFFFF : 0xB3000000);
        c.drawText(s, x, y, paint);
        paint.setFakeBoldText(false);
    }
}
