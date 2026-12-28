package kr.danmuji.seatmini;

import android.os.SystemClock;

/**
 * 자동 시트: 시동을 걸면 외기 온도를 한 번 보고, 추우면 열선(·핸들 열선), 더우면 통풍을 켭니다.
 *
 * - 시동당 한 번만 판단합니다. 주행 중 온도가 바뀌어도, 직접 끈 버튼을 다시 켜지 않습니다.
 * - 이미 켜져 있는 좌석은 건드리지 않습니다 (직접 켠 것·순정 기억과 다투지 않도록).
 * - 시동 직후 외기 온도는 늦게 들어옵니다. 들어올 때까지 기다렸다가 처음 값으로 판단하고,
 *   WAIT_MS 안에 안 들어오면 이번 주행은 건너뜁니다. (-40 같은 «아직 값 없음» 은 HMG-API 가 걸러 줍니다)
 * - HMG-API 가 처음 쓰는 명령이라 주인 허용을 기다리면, 허용될 때까지 잠깐씩 다시 보냅니다.
 *
 * tick() 은 블로킹 호출을 하므로 작업 스레드에서만 부릅니다.
 */
final class AutoSeat {

    interface Report { void said(String message); }

    static final long TICK_MS = 5000;
    private static final long WAIT_MS  = 5 * 60 * 1000;   // 외기 온도 기다리는 최대 시간
    private static final long RETRY_MS = 2 * 60 * 1000;   // 허용 기다리며 다시 보내는 최대 시간
    private static final long GAP_MS   = 2 * 60 * 1000;   // 이만큼 쉬었으면 (유닛이 잠들었다 깸) 새 시동으로 봄

    private final Prefs prefs;
    private final Report report;

    private long lastTick;          // elapsedRealtime: 잠든 시간까지 셉니다
    private Boolean lastReady;
    private long sessionStart = -1; // 이번 시동에서 판단을 시작한 때. -1 이면 판단 끝 (또는 시동 꺼짐)
    private long retryUntil = -1;   // 허용 대기로 다시 보내는 중이면 그 끝

    AutoSeat(Prefs prefs, Report report) {
        this.prefs = prefs;
        this.report = report;
    }

    void tick() {
        long now = SystemClock.elapsedRealtime();
        boolean gap = lastTick != 0 && now - lastTick > GAP_MS;
        lastTick = now;

        Boolean ready = readReady();
        // 새 시동: 서비스가 막 뜬 때 · 주행 준비가 꺼졌다 켜진 때 · 유닛이 한참 잠들었다 깬 때
        boolean newDrive = firstTick
                || (Boolean.FALSE.equals(lastReady) && Boolean.TRUE.equals(ready))
                || gap;
        firstTick = false;
        if (ready != null) lastReady = ready;
        if (Boolean.FALSE.equals(ready)) { sessionStart = -1; retryUntil = -1; return; }   // 시동 꺼짐
        if (newDrive) { sessionStart = now; retryUntil = -1; }

        if (!prefs.autoOn()) { sessionStart = -1; retryUntil = -1; return; }

        if (retryUntil != -1) {                 // 허용을 기다리며 다시 보내는 중
            if (now > retryUntil) { retryUntil = -1; return; }
            if (apply(lastTemp, true)) retryUntil = -1;
            return;
        }
        if (sessionStart == -1) return;          // 이번 시동은 이미 판단했음
        if (now - sessionStart > WAIT_MS) {      // 외기 온도가 끝내 안 들어옴
            sessionStart = -1;
            report.said(L.t("자동 시트: 외기 온도를 받지 못해 이번에는 건너뜀", "Auto seat: no outside temperature, skipped this time"));
            prefs.setAutoLast(stamp() + L.t("  외기 온도를 받지 못해 건너뜀", "  no outside temperature, skipped"));
            return;
        }
        Float t = readOutside();
        if (t == null) return;                   // 아직 값 없음: 다음 틱에 다시
        sessionStart = -1;                       // 이번 시동은 여기서 한 번만
        lastTemp = t;
        if (!apply(t, false)) retryUntil = now + RETRY_MS;
    }

    private boolean firstTick = true;
    private boolean acted;

    /** 직전 tick 에서 명령을 보냈는지 (위젯을 다시 읽게). 읽으면 지워집니다. */
    boolean justActed() { boolean a = acted; acted = false; return a; }
    private float lastTemp;

    /** 판단해서 명령을 보냅니다. 허용 대기로 거절된 게 있으면 false. */
    private boolean apply(float t, boolean retry) {
        boolean cold = t <= prefs.autoColdC(), hot = t >= prefs.autoHotC();
        int level = cold ? prefs.autoColdLevel() : hot ? prefs.autoHotLevel() : 0;
        boolean wheel = cold && prefs.autoColdWheel();
        if (level == 0 && !wheel) {              // 할 일 없음 (그 사이 온도이거나 끔으로 설정)
            if (!retry) prefs.setAutoLast(stamp() + L.t("  외기 ", "  outside ") + fmt(t) + "°C → "
                    + (cold || hot ? L.t("설정이 «끔» 이라 그대로 둠", "set to off, left as is") : L.t("기준 온도 사이라 그대로 둠", "between thresholds, left as is")));
            return true;
        }

        int fn = cold ? Api.HEAT : Api.VENT;
        StringBuilder done = new StringBuilder();
        boolean waiting = false;

        Api.Snapshot s = Api.read(prefs.autoPassenger(), wheel, false, false);
        if (s.error != null) return true;        // 데몬이 없으면 조용히 끝

        if (level > 0) {
            waiting |= seat(Api.DRIVER, s.driverRaw, fn, level, done);
            if (prefs.autoPassenger()) waiting |= seat(Api.PASSENGER, s.passengerRaw, fn, level, done);
        }
        if (wheel && s.wheelKnown && !s.wheel) {
            String r = Api.setWheel(true);
            if (isWaiting(r)) waiting = true;
            else if (ok(r)) done.append(done.length() > 0 ? ", " : "").append(L.t("핸들 열선", "wheel heat"));
        }

        if (done.length() > 0) {
            acted = true;
            String why = cold ? L.t("기준 ", "threshold ") + prefs.autoColdC() + L.t("°C 이하", "°C or below") : L.t("기준 ", "threshold ") + prefs.autoHotC() + L.t("°C 이상", "°C or above");
            String msg = L.t("자동 시트 · 외기 ", "Auto seat · outside ") + fmt(t) + "°C (" + why + ")\n" + done + L.t(" 켬", " on");
            report.said(msg);
            prefs.setAutoLast(stamp() + L.t("  외기 ", "  outside ") + fmt(t) + "°C (" + why + ") → " + done + L.t(" 켬", " on"));
        }
        if (waiting && !retry) report.said(L.t("자동 시트: HMG-API 허용을 기다리는 중 (화면의 확인창)", "Auto seat: waiting for HMG-API permission (dialog on screen)"));
        return !waiting;
    }

    /** 꺼져 있을 때만 켭니다. 허용 대기면 true. */
    private boolean seat(String seat, int raw, int fn, int level, StringBuilder done) {
        if (raw < 0 || Api.modeOf(raw) != Api.OFF) return false;   // 모르거나 이미 켜져 있음
        String r = Api.setSeat(seat, fn, level);
        if (isWaiting(r)) return true;
        if (ok(r)) {
            done.append(done.length() > 0 ? ", " : "")
                .append(Api.DRIVER.equals(seat) ? L.t("운전석 ", "driver ") : L.t("조수석 ", "passenger "))
                .append(fn == Api.HEAT ? L.t("열선 ", "heat ") : L.t("통풍 ", "vent ")).append(level).append(L.t("단", ""));
        }
        return false;
    }

    private static String stamp() {
        return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.KOREA).format(new java.util.Date());
    }

    private static boolean ok(String r)        { return r != null && r.startsWith("ok"); }
    private static boolean isWaiting(String r) { return r != null && r.startsWith("refused: waiting"); }

    private static String fmt(float t) {
        return t == Math.round(t) ? String.valueOf(Math.round(t)) : String.format(java.util.Locale.US, "%.1f", t);
    }

    private static Boolean readReady() {
        try {
            String v = Daemon.vehicle("hv.ready");
            return v == null ? null : Boolean.valueOf("1".equals(v.trim()));
        } catch (Exception e) { return null; }
    }

    private static Float readOutside() {
        try {
            String v = Daemon.vehicle("outside_temp");
            return v == null ? null : Float.valueOf(v.trim());
        } catch (Exception e) { return null; }
    }
}
