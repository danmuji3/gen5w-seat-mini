package kr.danmuji.seatmini;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/**
 * 위치 이동 모드가 있는 패널.
 *
 * 평소에는 끌리지 않습니다 — 버튼을 누르다 손가락이 조금 흔들려도 자리가 틀어지지 않게.
 * 패널을 2초 꾹 누르면 «이동 모드» 가 됩니다 (휴대폰 아이콘 옮기기처럼).
 *   - 테두리가 파랗게 바뀌고 오른쪽 위에 ✕ 가 뜹니다
 *   - 이때는 버튼이 눌리지 않고, 어디를 잡아도 패널이 끌립니다
 *   - ✕ 를 누르면 그 자리에 고정됩니다 (20초 동안 손대지 않아도 고정)
 * 끌 때마다 손을 떼는 순간 위치가 저장됩니다.
 */
public class DragPanel extends LinearLayout {

    public interface OnDrag {
        /** dx, dy 는 누르기 시작한 자리에서의 거리. done 이면 손을 뗀 것입니다. */
        void onDrag(int dx, int dy, boolean done);
    }

    static final long HOLD_MS = 2000;       // 꾹 누르는 시간
    static final long IDLE_MS = 20000;      // 이동 모드에서 이만큼 가만 있으면 고정

    private OnDrag listener;
    private final int slop;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float unit = 1f;

    private float downX, downY;
    private boolean moving;        // 이동 모드
    private boolean held;          // 이번 누름에서 꾹 누르기가 끝남 (손 뗄 때 버튼이 눌리지 않게)
    private boolean dragging;
    private boolean onClose;       // ✕ 를 누르기 시작함

    public DragPanel(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setWillNotDraw(false);
    }

    public void setOnDrag(OnDrag l) { listener = l; }
    public void setUnit(float u)    { unit = u; }
    public boolean isMoving()       { return moving; }

    private final Runnable holdDone = new Runnable() {
        public void run() {
            held = true;
            setMoving(true);
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
    };

    private final Runnable idle = new Runnable() {
        public void run() { setMoving(false); }
    };

    private void setMoving(boolean m) {
        moving = m;
        h.removeCallbacks(idle);
        if (m) h.postDelayed(idle, IDLE_MS);
        invalidate();
    }

    // ── 터치 ────────────────────────────────────────────────────────────────

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (listener == null) return false;
        if (moving) return true;                         // 이동 모드: 버튼 대신 패널이 받습니다
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY();
                held = false;
                h.postDelayed(holdDone, HOLD_MS);
                return false;                            // 평소처럼 버튼이 눌립니다
            case MotionEvent.ACTION_MOVE:
                if (held) return true;
                if (dist(e) > slop * 3) h.removeCallbacks(holdDone);   // 많이 움직이면 꾹 누르기 아님
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                h.removeCallbacks(holdDone);
                return held;                             // 꾹 누른 뒤 손 뗀 건 버튼 누름이 아님
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (listener == null) return false;
        if (!moving) {
            // 버튼 사이 빈 곳을 누른 경우 여기로 바로 옵니다. 꾹 누르기 판정을 여기서도 합니다.
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX(); downY = e.getRawY();
                    held = false;
                    h.removeCallbacks(holdDone);
                    h.postDelayed(holdDone, HOLD_MS);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (dist(e) > slop * 3) h.removeCallbacks(holdDone);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    h.removeCallbacks(holdDone);
                    held = false;
                    break;
            }
            return true;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY();
                dragging = false;
                onClose = closeHit(e.getX(), e.getY());
                h.removeCallbacks(idle);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (onClose) return true;
                if (!dragging && dist(e) > slop) dragging = true;
                if (dragging) listener.onDrag(Math.round(e.getRawX() - downX),
                                              Math.round(e.getRawY() - downY), false);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    listener.onDrag(Math.round(e.getRawX() - downX),
                                    Math.round(e.getRawY() - downY), true);
                    dragging = false;
                }
                held = false;
                if (onClose && closeHit(e.getX(), e.getY())) setMoving(false);   // ✕: 여기에 고정
                else h.postDelayed(idle, IDLE_MS);
                onClose = false;
                return true;
        }
        return true;
    }

    private float dist(MotionEvent e) {
        float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
        return Math.max(Math.abs(dx), Math.abs(dy));
    }

    // ── ✕ 와 테두리 ─────────────────────────────────────────────────────────

    private float closeR() { return Math.max(12f * unit, Math.min(getWidth(), getHeight()) * 0.16f); }

    private boolean closeHit(float x, float y) {
        float r = closeR();
        float cx = getWidth() - r, cy = r;
        return Math.abs(x - cx) <= r * 1.6f && Math.abs(y - cy) <= r * 1.6f;   // 손가락용으로 넉넉하게
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        if (!moving) return;
        float w = getWidth(), ht = getHeight();
        // 이동 모드: 버튼을 흐리게 덮고 파란 테두리
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x66000000);
        rect.set(0, 0, w, ht);
        c.drawRoundRect(rect, 16 * unit, 16 * unit, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, 3 * unit));
        paint.setColor(0xFF2BB3FF);
        rect.inset(paint.getStrokeWidth() / 2, paint.getStrokeWidth() / 2);
        c.drawRoundRect(rect, 16 * unit, 16 * unit, paint);

        // ✕
        float r = closeR(), cx = w - r, cy = r;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF2BB3FF);
        c.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xFFFFFFFF);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(2f, r * 0.2f));
        float a = r * 0.42f;
        c.drawLine(cx - a, cy - a, cx + a, cy + a, paint);
        c.drawLine(cx + a, cy - a, cx - a, cy + a, paint);
    }

    @Override
    protected void onDetachedFromWindow() {
        h.removeCallbacks(holdDone);
        h.removeCallbacks(idle);
        super.onDetachedFromWindow();
    }
}
