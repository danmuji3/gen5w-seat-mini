package kr.danmuji.seatmini;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/**
 * 끌어서 옮길 수 있는 패널.
 *
 * 버튼에 그냥 터치 리스너를 달면 버튼이 터치를 먼저 먹어서 끌리지 않습니다.
 * 그래서 손가락이 일정 거리 넘게 움직였을 때만 부모가 터치를 가로챕니다.
 * 그 전까지는 버튼이 그대로 눌립니다 — 눌러서 켜는 것과 끌어서 옮기는 것이 섞이지 않습니다.
 */
public class DragPanel extends LinearLayout {

    public interface OnDrag {
        /** dx, dy 는 누르기 시작한 자리에서의 거리. done 이면 손을 뗀 것입니다. */
        void onDrag(int dx, int dy, boolean done);
    }

    private OnDrag listener;
    private final int slop;
    private float downX, downY;
    private boolean dragging;

    public DragPanel(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    public void setOnDrag(OnDrag l) { listener = l; }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (listener == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY();
                dragging = false;
                return false;                       // 먼저 버튼에게 기회를 줍니다
            case MotionEvent.ACTION_MOVE:
                if (!dragging && dist(e) > slop) {
                    dragging = true;
                    return true;                    // 여기서부터 내가 받습니다
                }
                return false;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (listener == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && dist(e) > slop) dragging = true;
                if (dragging) {
                    listener.onDrag(Math.round(e.getRawX() - downX),
                                    Math.round(e.getRawY() - downY), false);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    listener.onDrag(Math.round(e.getRawX() - downX),
                                    Math.round(e.getRawY() - downY), true);
                    dragging = false;
                }
                return true;
        }
        return false;
    }

    private float dist(MotionEvent e) {
        float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
        return Math.max(Math.abs(dx), Math.abs(dy));
    }
}
