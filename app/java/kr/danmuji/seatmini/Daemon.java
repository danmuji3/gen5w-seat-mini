package kr.danmuji.seatmini;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * hmgapid — HMG-API 의 데몬(추상 소켓 @hmgapid) 과 말하는 부분.
 * 앱을 uid 로 알아보기 때문에 root 가 필요 없고, mod.json 에 적어 둔 것만 답해 줍니다.
 *
 *   vehicle &lt;name&gt;            mod.json 의 read 에 있는 차량 값 ("이름 값", 없으면 "-")
 *   vehicle-do &lt;cmd&gt; ...      mod.json 의 commands 에 있는 차량 명령
 *
 * 전문 형식: "LFD1", 인자 개수, 인자마다 길이 + UTF-8 (길이는 32비트 리틀엔디언).
 * 답은 프레임(타입 1바이트, 길이, 데이터): 'O' 출력, 'X' 종료코드(0 이면 성공).
 * 호출이 블로킹되니 UI 스레드에서 부르면 안 됩니다.
 *
 * 출처: gen5w-basic-seats-comfort (DeFlight, MIT) 의 common/com/deflight/comfort/Daemon.java.
 *       전문 형식과 소켓 처리를 그대로 옮기고 차량 호출 두 개만 덧붙였습니다.
 */
public final class Daemon {
    private Daemon() {}

    static final int TIMEOUT_MS = 8000;   // 값 하나 읽는 데 hmgapid 가 3초쯤 걸릴 수 있습니다

    /** mod.json 의 read 에 있는 차량 값. 값이 없으면 null. */
    public static String vehicle(String name) throws IOException {
        String out = ok(call("vehicle", name));
        String t = out.trim();
        if (t.length() == 0 || "-".equals(t)) return null;
        int sp = t.indexOf(' ');                       // "이름 값" 으로 옵니다
        String v = sp < 0 ? t : t.substring(sp + 1).trim();
        return (v.length() == 0 || "-".equals(v)) ? null : v;
    }

    /** 차량 명령. 성공하면 "ok ...", 거절되면 "refused: ..." 가 그대로 돌아옵니다. */
    public static String vehicleDo(String... args) throws IOException {
        String[] a = new String[args.length + 1];
        a[0] = "vehicle-do";
        System.arraycopy(args, 0, a, 1, args.length);
        String[] r = call(a);
        return r[1].trim();                            // 거절도 답이라 종료코드를 따지지 않습니다
    }

    private static String ok(String[] r) throws IOException {
        if (!"0".equals(r[0])) throw new IOException(L.t("HMG-API 거절 (", "HMG-API refused (") + r[0] + "): " + r[1].trim());
        return r[1];
    }

    /** {종료코드, 출력} */
    public static String[] call(String... args) throws IOException {
        LocalSocket s = new LocalSocket();
        try {
            try {
                s.connect(new LocalSocketAddress("hmgapid", LocalSocketAddress.Namespace.ABSTRACT));
            } catch (IOException e) {
                throw new IOException(L.t("HMG-API 가 돌고 있지 않습니다", "HMG-API is not running"));
            }
            s.setSoTimeout(TIMEOUT_MS);
            ByteArrayOutputStream req = new ByteArrayOutputStream();
            req.write(new byte[] { 'L', 'F', 'D', '1' });
            u32(req, args.length);
            for (String a : args) {
                byte[] b = a.getBytes("UTF-8");
                u32(req, b.length);
                req.write(b);
            }
            OutputStream out = s.getOutputStream();
            out.write(req.toByteArray());
            out.flush();

            DataInputStream in = new DataInputStream(s.getInputStream());
            ByteArrayOutputStream text = new ByteArrayOutputStream();
            int code = -1;
            while (true) {
                int type = in.read();
                if (type < 0) break;
                byte[] n = new byte[4];
                in.readFully(n);
                int len = (n[0] & 0xff) | (n[1] & 0xff) << 8 | (n[2] & 0xff) << 16 | (n[3] & 0xff) << 24;
                if (len < 0 || len > (1 << 20)) throw new IOException(L.t("HMG-API: 답이 이상합니다", "HMG-API: bad reply"));
                byte[] data = new byte[len];
                in.readFully(data);
                if (type == 'O') text.write(data);
                else if (type == 'X' && len == 4) {
                    code = (data[0] & 0xff) | (data[1] & 0xff) << 8
                         | (data[2] & 0xff) << 16 | (data[3] & 0xff) << 24;
                    break;
                }
            }
            return new String[] { String.valueOf(code), text.toString("UTF-8") };
        } finally {
            s.close();
        }
    }

    private static void u32(ByteArrayOutputStream o, int v) {
        o.write(v & 0xff);
        o.write(v >> 8 & 0xff);
        o.write(v >> 16 & 0xff);
        o.write(v >> 24 & 0xff);
    }
}
