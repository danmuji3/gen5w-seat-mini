package kr.danmuji.seatmini;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * 아이콘을 코드에서 그립니다. 구버전 aapt 라 벡터 드로어블을 못 쓰기도 하고,
 * 크기 세 단계(작게·보통·크게)에서 선 굵기까지 같이 늘어나야 깔끔해서입니다.
 *
 * 모든 모양은 24×24 칸 안에서 만들고, 그릴 때 원하는 크기로 늘립니다.
 *   열선   채운 불꽃
 *   통풍   두꺼운 6갈래 눈송이
 *   핸들   핸들 + 작은 채운 불꽃
 *   좌석   정면에서 본 좌석 (버튼 좌상단 작은 표시)
 */
public final class Icons {
    private Icons() {}

    private static final float BOX = 24f;

    private static Path FLAME, SNOW, WHEEL, SEAT;

    // ── 모양 ────────────────────────────────────────────────────────────────

    /** 채운 불꽃. 왼쪽에 안으로 말린 혀가 있어 불꽃으로 읽힙니다. */
    public static Path flame() {
        if (FLAME != null) return FLAME;
        Path p = new Path();
        p.moveTo(12f, 2.0f);
        p.cubicTo(14.8f, 6.2f, 18.8f, 8.8f, 18.8f, 14.0f);
        p.cubicTo(18.8f, 18.3f, 15.4f, 21.8f, 12f, 21.8f);
        p.cubicTo(8.6f, 21.8f, 5.2f, 18.3f, 5.2f, 14.0f);
        p.cubicTo(5.2f, 10.6f, 7.4f, 8.4f, 8.8f, 5.6f);
        p.cubicTo(9.4f, 8.2f, 10.6f, 9.2f, 11.4f, 9.6f);
        p.cubicTo(11.2f, 6.6f, 11.4f, 4.2f, 12f, 2.0f);
        p.close();
        FLAME = p;
        return p;
    }

    /** 두꺼운 6갈래 눈송이. 선이 굵어 거미 다리로 보이지 않습니다. */
    public static Path snowflake() {
        if (SNOW != null) return SNOW;
        Path p = new Path();
        p.moveTo(12f, 4.6f);   p.lineTo(12f, 19.4f);
        p.moveTo(5.59f, 8.3f); p.lineTo(18.41f, 15.7f);
        p.moveTo(5.59f, 15.7f);p.lineTo(18.41f, 8.3f);
        SNOW = p;
        return p;
    }
    public static final float SNOW_STROKE = 3.1f;

    /** 핸들 (테두리·중앙·살). 작은 불꽃은 따로 채워 그립니다. */
    public static Path wheel() {
        if (WHEEL != null) return WHEEL;
        Path p = new Path();
        p.addCircle(10f, 14.2f, 6.6f, Path.Direction.CW);
        p.addCircle(10f, 14.2f, 2.1f, Path.Direction.CW);
        p.moveTo(3.4f, 13.3f);  p.lineTo(7.9f, 13.3f);
        p.moveTo(12.1f, 13.3f); p.lineTo(16.6f, 13.3f);
        p.moveTo(10f, 16.3f);   p.lineTo(10f, 20.8f);
        WHEEL = p;
        return p;
    }
    public static final float WHEEL_STROKE = 1.9f;

    /** 정면에서 본 좌석 — 머리받침·등받이·방석. 옆모습처럼 꺾이지 않습니다. */
    public static Path seat() {
        if (SEAT != null) return SEAT;
        Path p = new Path();
        p.addRoundRect(new RectF(9.3f, 2.4f, 14.7f, 5.8f), 1.5f, 1.5f, Path.Direction.CW);
        p.addRoundRect(new RectF(7.4f, 5.4f, 16.6f, 13.6f),
                new float[] { 2f, 2f, 2f, 2f, 0f, 0f, 0f, 0f }, Path.Direction.CW);
        p.addRoundRect(new RectF(3.6f, 14.6f, 20.4f, 19.7f), 1.8f, 1.8f, Path.Direction.CW);
        SEAT = p;
        return p;
    }
    public static final float SEAT_STROKE = 2.3f;

    // ── 그리기 ──────────────────────────────────────────────────────────────

    /** 24칸 모양을 (cx, cy) 가운데에 size 크기로 그립니다. 선 굵기도 같이 늘어납니다. */
    public static void draw(Canvas c, Path shape, float cx, float cy, float size,
                            Paint paint, float stroke24) {
        float s = size / BOX;
        int save = c.save();
        c.translate(cx - size / 2f, cy - size / 2f);
        c.scale(s, s);
        if (stroke24 > 0f) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke24);
        } else {
            paint.setStyle(Paint.Style.FILL);
        }
        c.drawPath(shape, paint);
        c.restoreToCount(save);
    }

    /** 핸들 열선: 핸들은 선으로, 오른쪽 위 작은 불꽃은 채워서. */
    public static void drawWheel(Canvas c, float cx, float cy, float size, Paint paint) {
        float s = size / BOX;
        int save = c.save();
        c.translate(cx - size / 2f, cy - size / 2f);
        c.scale(s, s);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(WHEEL_STROKE);
        c.drawPath(wheel(), paint);

        int save2 = c.save();
        c.translate(14.9f, 0.5f);
        c.scale(0.40f, 0.40f);
        paint.setStyle(Paint.Style.FILL);
        c.drawPath(flame(), paint);
        c.restoreToCount(save2);

        c.restoreToCount(save);
    }

    public static void drawFlame(Canvas c, float cx, float cy, float size, Paint paint) {
        draw(c, flame(), cx, cy, size, paint, 0f);
    }

    public static void drawSnowflake(Canvas c, float cx, float cy, float size, Paint paint) {
        draw(c, snowflake(), cx, cy, size, paint, SNOW_STROKE);
    }

    public static void drawSeat(Canvas c, float cx, float cy, float size, Paint paint) {
        draw(c, seat(), cx, cy, size, paint, SEAT_STROKE);
    }
}
