package kr.danmuji.seatmini;

import android.os.SystemClock;

import java.util.HashMap;
import java.util.Map;

/**
 * 자동 단계 낮추기: 열선·통풍이 한 단계에 일정 시간 머물면 한 단계 내리고, 핸들 열선은 일정 시간 뒤 끕니다.
 *
 *   3단 → 2단   (기본 켬, 20분)   뒷좌석(2단)은 «강 → 약» 에 이 설정을 씁니다
 *   2단 → 1단   (기본 끔, 20분)
 *   핸들 열선 끄기 (기본 켬, 10분)
 *
 * 시간은 «그 단계가 된 때» 부터 셉니다. 버튼·차 버튼·자동 시트 등 무엇으로든 단계가 바뀌면
 * 처음부터 다시 셉니다. 바꾼 것은 자동으로 바꿀 때만 알립니다.
 * 시동이 꺼지거나(hv.ready 0) 유닛이 한참 잠들었다 깨면 기록을 비웁니다.
 *
 * tick() 은 블로킹 호출을 하므로 작업 스레드에서만 부릅니다.
 */
final class SeatTimer {

    interface Report { void said(String message); }

    static final long TICK_MS = 15000;
    private static final long GAP_MS = 2 * 60 * 1000;

    private final Prefs prefs;
    private final Report report;

    /** 좌석·핸들마다 «지금 상태» 와 «그 상태가 된 때». 상태 키: 예) "heat3", "vent2", "wheel1". */
    private final Map<String, String> state = new HashMap<String, String>();
    private final Map<String, Long> since = new HashMap<String, Long>();
    private long lastTick;
    private boolean acted;

    SeatTimer(Prefs prefs, Report report) { this.prefs = prefs; this.report = report; }

    boolean justActed() { boolean a = acted; acted = false; return a; }

    static boolean anyOn(Prefs p) { return p.timer32On() || p.timer21On() || p.wheelOffOn(); }

    void tick() {
        long now = SystemClock.elapsedRealtime();
        if (lastTick != 0 && now - lastTick > GAP_MS) { state.clear(); since.clear(); }   // 잠들었다 깸
        lastTick = now;
        if (!anyOn(prefs)) { state.clear(); since.clear(); return; }

        Api.Snapshot s = Api.read(true, true, true, true);
        if (s.error != null) return;
        if (s.hvKnown && !s.hvReady) { state.clear(); since.clear(); return; }   // 시동 꺼짐

        front(Api.DRIVER, L.t("운전석", "Driver"), s.driverRaw, now);
        front(Api.PASSENGER, L.t("조수석", "Passenger"), s.passengerRaw, now);
        rear(Api.REAR_LEFT, L.t("뒤 왼쪽", "Rear left"), s.rearLeftRaw, now);
        rear(Api.REAR_RIGHT, L.t("뒤 오른쪽", "Rear right"), s.rearRightRaw, now);
        if (s.wheelKnown) wheel(s.wheel, now);
    }

    /** 이 키의 상태가 바뀌었으면 시간을 새로 셉니다. 그 상태로 지난 분을 돌려줍니다. */
    private long elapsedMin(String key, String st, long now) {
        if (!st.equals(state.get(key))) { state.put(key, st); since.put(key, now); }
        return (now - since.get(key)) / 60000L;
    }

    private void front(String seat, String name, int raw, long now) {
        if (raw < 0) return;
        int mode = Api.modeOf(raw), level = Api.levelOf(raw);
        String st = mode == Api.OFF ? "off" : (mode == Api.HEAT ? "heat" : "vent") + level;
        long min = elapsedMin(seat, st, now);
        if (mode == Api.OFF) return;
        String fn = mode == Api.HEAT ? L.t("열선", "heat") : L.t("통풍", "vent");
        if (level == 3 && prefs.timer32On() && min >= prefs.timer32Min()) {
            lower(seat, mode, 2, name + " " + fn + L.t(" 3단 → 2단 (", " level 3 → 2 (") + prefs.timer32Min() + L.t("분 지남)", " min)"));
        } else if (level == 2 && prefs.timer21On() && min >= prefs.timer21Min()) {
            lower(seat, mode, 1, name + " " + fn + L.t(" 2단 → 1단 (", " level 2 → 1 (") + prefs.timer21Min() + L.t("분 지남)", " min)"));
        }
    }

    private void rear(String seat, String name, int raw, long now) {
        if (raw < 0) return;
        int lv = Api.rearLevel(raw);                       // 0 꺼짐, 1 약, 2 강
        long min = elapsedMin(seat, "rear" + lv, now);
        if (lv == 2 && prefs.timer32On() && min >= prefs.timer32Min()) {
            String r = Api.setRear(seat, 1);
            done(r, name + L.t(" 열선 강 → 약 (", " heat high → low (") + prefs.timer32Min() + L.t("분 지남)", " min)"));
        }
    }

    private void wheel(boolean on, long now) {
        long min = elapsedMin("wheel", on ? "on" : "off", now);
        if (on && prefs.wheelOffOn() && min >= prefs.wheelOffMin()) {
            done(Api.setWheel(false), L.t("핸들 열선 끔 (", "Wheel heat off (") + prefs.wheelOffMin() + L.t("분 지남)", " min)"));
        }
    }

    private void lower(String seat, int mode, int level, String msg) {
        done(Api.setSeat(seat, mode, level), msg);
    }

    private void done(String r, String msg) {
        if (r == null || !r.startsWith("ok")) return;      // 거절·실패면 다음 틱에 다시 (상태가 그대로라)
        acted = true;
        report.said(L.t("자동: ", "Auto: ") + msg);
        prefs.setAutoLast(new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.KOREA)
                .format(new java.util.Date()) + "  " + msg);
    }
}
