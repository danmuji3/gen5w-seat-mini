package kr.danmuji.seatmini;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 설정대로 패널을 만듭니다. 지도 위 위젯(OverlayService)과 설정 화면 미리보기(PreviewScreen)가
 * 같은 코드로 만들어서, 미리보기가 실제와 어긋나지 않습니다.
 */
public final class PanelFactory {

    /** 화면 가장자리에서 떨어지는 기본 거리 (Units 칸). */
    public static final int MARGIN = 12;

    public static final class Panel {
        public final DragPanel view;
        public final int gravity;
        public final String group;
        Panel(DragPanel view, int gravity, String group) {
            this.view = view; this.gravity = gravity; this.group = group;
        }
    }

    public static final class Built {
        public final List<Panel> panels = new ArrayList<Panel>();
        public SeatButton driverHeat, driverVent, passHeat, passVent, wheel, rearLeft, rearRight;
        public TextView diag;
    }

    private PanelFactory() {}

    /** 묶음이 화면 어느 가장자리에 붙는지. */
    public static int gravityFor(String group, String layout) {
        if ("L".equals(group)) return Gravity.LEFT  | Gravity.CENTER_VERTICAL;
        if ("R".equals(group)) return Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        if (Prefs.L_BR.equals(layout)) return Gravity.RIGHT | Gravity.BOTTOM;
        if (Prefs.L_BC.equals(layout)) return Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        return Gravity.LEFT | Gravity.BOTTOM;
    }

    public static Built build(Context c, Prefs prefs, Theme theme, float unit, boolean withDiag) {
        Built b = new Built();
        SeatButton.Dim dim = SeatButton.Dim.of(prefs.size());
        boolean labels  = prefs.showLabels();
        boolean heatTop = prefs.heatFirst();
        String layout   = prefs.layout();
        boolean split   = Prefs.L_SPLIT.equals(layout);

        String drv = c.getString(R.string.seat_driver), pas = c.getString(R.string.seat_passenger);
        String heat = c.getString(R.string.fn_heat), vent = c.getString(R.string.fn_vent);

        if (prefs.showDriverHeat()) b.driverHeat = btn(c, theme, dim, labels, unit, SeatButton.FN_HEAT, drv, heat, false);
        if (prefs.showDriverVent()) b.driverVent = btn(c, theme, dim, labels, unit, SeatButton.FN_VENT, drv, vent, false);
        if (prefs.showPassHeat())   b.passHeat   = btn(c, theme, dim, labels, unit, SeatButton.FN_HEAT, pas, heat, false);
        if (prefs.showPassVent())   b.passVent   = btn(c, theme, dim, labels, unit, SeatButton.FN_VENT, pas, vent, false);
        // 뒷좌석 열선은 약·강 2단입니다 (차 뒷좌석 버튼도 2칸)
        if (prefs.showRearLeft())  b.rearLeft  = btn(c, theme, dim, labels, unit, SeatButton.FN_HEAT,
                c.getString(R.string.seat_rear_left), heat, false).setSteps(2);
        if (prefs.showRearRight()) b.rearRight = btn(c, theme, dim, labels, unit, SeatButton.FN_HEAT,
                c.getString(R.string.seat_rear_right), heat, false).setSteps(2);
        if (prefs.showWheel()) b.wheel = split
                ? btn(c, theme, dim, labels, unit, SeatButton.FN_WHEEL, c.getString(R.string.fn_wheel_short), "", false)
                : btn(c, theme, dim, labels, unit, SeatButton.FN_WHEEL, c.getString(R.string.fn_wheel), "", true);

        if (withDiag) b.diag = diag(c);

        if (split) {
            DragPanel left = null, right = null;
            // 뒷좌석은 같은 쪽 묶음 맨 아래에 붙습니다
            if (b.driverHeat != null || b.driverVent != null || b.wheel != null || b.rearLeft != null) {
                left = panel(c, theme, unit);
                addOrdered(left, b.driverHeat, b.driverVent, heatTop, unit);
                add(left, b.wheel, unit);
                add(left, b.rearLeft, unit);
            }
            if (b.passHeat != null || b.passVent != null || b.rearRight != null) {
                right = panel(c, theme, unit);
                addOrdered(right, b.passHeat, b.passVent, heatTop, unit);
                add(right, b.rearRight, unit);
            }
            if (b.diag != null) add(left != null ? left : right, b.diag, unit);
            if (left  != null) b.panels.add(new Panel(left,  gravityFor("L", layout), "L"));
            if (right != null) b.panels.add(new Panel(right, gravityFor("R", layout), "R"));
        } else {
            DragPanel one = panel(c, theme, unit);
            if (b.driverHeat != null || b.driverVent != null) {
                LinearLayout row = row(c);
                addOrdered(row, b.driverHeat, b.driverVent, heatTop, unit);
                add(one, row, unit);
            }
            if (b.passHeat != null || b.passVent != null) {
                LinearLayout row = row(c);
                addOrdered(row, b.passHeat, b.passVent, heatTop, unit);
                add(one, row, unit);
            }
            if (b.rearLeft != null || b.rearRight != null) {
                LinearLayout row = row(c);
                add(row, b.rearLeft, unit);
                add(row, b.rearRight, unit);
                add(one, row, unit);
            }
            add(one, b.wheel, unit);
            boolean hasButtons = one.getChildCount() > 0;
            add(one, b.diag, unit);
            if (hasButtons) b.panels.add(new Panel(one, gravityFor("U", layout), "U"));
        }
        return b;
    }

    private static SeatButton btn(Context c, Theme theme, SeatButton.Dim dim, boolean labels, float unit,
                                  int fn, String seat, String name, boolean wide) {
        SeatButton s = new SeatButton(c).setup(fn, seat, name, wide).setUnit(unit);
        s.apply(theme, dim, labels);
        return s;
    }

    private static DragPanel panel(Context c, Theme theme, float unit) {
        DragPanel l = new DragPanel(c);
        l.setUnit(unit);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Math.max(1, Math.round(6 * unit));
        l.setPadding(p, p, p, p);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(theme.panel);
        bgd.setCornerRadius((theme.radiusDp + 4) * unit);
        if (theme.panelBorder != 0) bgd.setStroke(Math.max(1, Math.round(unit)), theme.panelBorder);
        l.setBackgroundDrawable(bgd);
        return l;
    }

    private static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private static void add(ViewGroup parent, View v, float unit) {
        if (parent == null || v == null) return;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int g = Math.round(3 * unit);
        lp.setMargins(g, g, g, g);
        parent.addView(v, lp);
    }

    private static void addOrdered(ViewGroup parent, View heat, View vent, boolean heatTop, float unit) {
        if (heatTop) { add(parent, heat, unit); add(parent, vent, unit); }
        else         { add(parent, vent, unit); add(parent, heat, unit); }
    }

    private static TextView diag(Context c) {
        TextView t = new TextView(c);
        t.setTextColor(0xFF9FD9FF);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        t.setText("읽는 중…");
        return t;
    }
}
