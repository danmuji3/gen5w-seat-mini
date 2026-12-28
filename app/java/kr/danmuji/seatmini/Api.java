package kr.danmuji.seatmini;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 차량 읽기·명령을 이 앱이 쓰는 모양으로 바꿔 주는 층.
 *
 * HMG-API 가 알려 주는 seat_state 는 좌석 하나의 «공조 단계» 를 숫자 하나로 줍니다.
 *   2        꺼짐
 *   3, 4, 5  통풍 1·2·3단
 *   6, 7, 8  열선 1·2·3단
 * 열선과 통풍이 같은 단계를 나눠 쓰기 때문에, 열선을 켜면 통풍은 저절로 꺼집니다.
 * 버튼도 그 규칙을 그대로 따릅니다.
 *
 * 호출이 모두 블로킹이라 UI 스레드에서 부르면 안 됩니다.
 */
public final class Api {
    private Api() {}

    public static final int OFF = 0, HEAT = 1, VENT = 2;

    public static final String DRIVER = "driver", PASSENGER = "passenger",
                               REAR_LEFT = "rear_left", REAR_RIGHT = "rear_right";

    /** 2단 좌석(중간 단계가 없는 차)으로 밝혀진 좌석. 거절 답을 보고 채웁니다. */
    private static final Map<String, Boolean> TWO_STEP = new HashMap<String, Boolean>();

    // ── 읽기 ────────────────────────────────────────────────────────────────

    /** 차량에서 한 번에 읽어 온 상태. */
    public static final class Snapshot {
        public int driverRaw = -1, passengerRaw = -1;   // seat_state 원본, -1 이면 모름
        public int rearLeftRaw = -1, rearRightRaw = -1; // 뒷좌석 (열선만)
        public boolean wheel;
        public boolean wheelKnown;
        public boolean hvReady;
        public boolean hvKnown;                         // hv.ready 값이 들어왔는지
        public String error;                            // 읽기 자체가 실패했을 때만 채워집니다
        public String diag = "";                        // 진단 화면에 그대로 보여 줄 원본
    }

    public static Snapshot read(boolean withPassenger, boolean withWheel,
                                boolean withRearLeft, boolean withRearRight) {
        Snapshot s = new Snapshot();
        StringBuilder d = new StringBuilder();
        try {
            String dv = Daemon.vehicle("seat_state." + DRIVER);
            s.driverRaw = num(dv);
            d.append("seat_state.driver=").append(dv == null ? "-" : dv);

            if (withPassenger) {
                String pv = Daemon.vehicle("seat_state." + PASSENGER);
                s.passengerRaw = num(pv);
                d.append("  seat_state.passenger=").append(pv == null ? "-" : pv);
            }
            if (withRearLeft) {
                String rv = Daemon.vehicle("seat_state." + REAR_LEFT);
                s.rearLeftRaw = num(rv);
                d.append("  seat_state.rear_left=").append(rv == null ? "-" : rv);
            }
            if (withRearRight) {
                String rv = Daemon.vehicle("seat_state." + REAR_RIGHT);
                s.rearRightRaw = num(rv);
                d.append("  seat_state.rear_right=").append(rv == null ? "-" : rv);
            }
            if (withWheel) {
                String wv = Daemon.vehicle("wheel_heat");
                s.wheelKnown = wv != null;
                s.wheel = "1".equals(wv);
                d.append("  wheel_heat=").append(wv == null ? "-" : wv);
            }
            String ot = Daemon.vehicle("outside_temp");
            d.append("  outside_temp=").append(ot == null ? "-" : ot);
            String hv = Daemon.vehicle("hv.ready");
            s.hvReady = "1".equals(hv);
            s.hvKnown = hv != null;
            d.append("  hv.ready=").append(hv == null ? "-" : hv);
        } catch (IOException e) {
            s.error = e.getMessage();
            d.append(L.t("  읽기 실패: ", "  read failed: ")).append(e.getMessage());
        }
        s.diag = d.toString();
        return s;
    }

    /** 12V 배터리 잔량 %, 모르면 -1. */
    public static int battery12v() {
        try {
            String v = Daemon.vehicle("battery12v.soc");
            if (v == null) return -1;
            return Math.round(Float.parseFloat(v.trim()));
        } catch (Exception e) { return -1; }
    }

    private static int num(String v) {
        if (v == null) return -1;
        try { return Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return -1; }
    }

    // ── 상태 풀이 ───────────────────────────────────────────────────────────

    /** seat_state 원본에서 무엇이 켜졌는지. */
    public static int modeOf(int raw) {
        if (raw >= 6 && raw <= 8) return HEAT;
        if (raw >= 3 && raw <= 5) return VENT;
        return OFF;
    }

    /** seat_state 원본에서 몇 단인지 (1~3, 꺼졌거나 모르면 0). */
    public static int levelOf(int raw) {
        if (raw >= 6 && raw <= 8) return raw - 5;
        if (raw >= 3 && raw <= 5) return raw - 2;
        return 0;
    }

    /** 이 버튼(열선이냐 통풍이냐)이 보여 줄 단계. 다른 쪽이 켜져 있으면 0. */
    public static int levelFor(int raw, int function) {
        return modeOf(raw) == function ? levelOf(raw) : 0;
    }

    /**
     * 뒷좌석(2단) 열선 단계: 0 꺼짐, 1 약, 2 강.
     * HMG-API 는 2단 좌석의 «강» 을 열선 3단 값(8)으로, «약» 을 1단 값(6)으로 보냅니다.
     */
    public static int rearLevel(int raw) {
        if (modeOf(raw) != HEAT) return 0;
        return raw == 6 ? 1 : 2;
    }

    /** 뒷좌석: 꺼짐 → 강 → 약 → 꺼짐. */
    public static int nextRear(int current) {
        return current == 0 ? 2 : current == 2 ? 1 : 0;
    }

    /** 뒷좌석 열선 설정 (0 꺼짐, 1 약, 2 강). */
    public static String setRear(String seat, int level) {
        return setSeat(seat, HEAT, level == 2 ? 3 : level);
    }

    // ── 누를 때 ────────────────────────────────────────────────────────────

    /**
     * 다음 단계. 꺼짐 → 3단 → 2단 → 1단 → 꺼짐 으로 돕니다 (차 실물 버튼과 같은 차례).
     * 2단 좌석으로 밝혀진 곳은 중간을 건너뜁니다.
     */
    public static int nextLevel(String seat, int current) {
        boolean two = Boolean.TRUE.equals(TWO_STEP.get(seat));
        if (current == 0) return 3;
        if (current == 3) return two ? 1 : 2;
        if (current == 2) return 1;
        return 0;
    }

    private static String levelName(int level) {
        switch (level) {
            case 1:  return "low";
            case 2:  return "medium";
            case 3:  return "high";
            default: return "off";
        }
    }

    /**
     * 좌석 열선·통풍을 설정합니다. 답을 그대로 돌려줍니다 ("ok ..." 또는 "refused: ...").
     * 2단 좌석이라 중간이 거절되면, 그 사실을 기억하고 1단으로 다시 보냅니다.
     */
    public static String setSeat(String seat, int function, int level) {
        String cmd = function == VENT ? "seat_vent" : "seat_heat";
        try {
            String r = Daemon.vehicleDo(cmd, seat, levelName(level));
            if (r != null && r.startsWith("refused") && r.contains("two levels")) {
                TWO_STEP.put(seat, Boolean.TRUE);
                return Daemon.vehicleDo(cmd, seat, levelName(1));
            }
            return r;
        } catch (IOException e) {
            return L.t("실패: ", "failed: ") + e.getMessage();
        }
    }

    public static String setWheel(boolean on) {
        try {
            return Daemon.vehicleDo("wheel_heat", on ? "on" : "off");
        } catch (IOException e) {
            return L.t("실패: ", "failed: ") + e.getMessage();
        }
    }

    /** 뒷좌석에는 통풍이 없습니다 (HMG-API 도 거절합니다). 뒷좌석은 보통 2단(약·강)입니다. */
    public static boolean canVent(String seat) {
        return DRIVER.equals(seat) || PASSENGER.equals(seat);
    }
}
