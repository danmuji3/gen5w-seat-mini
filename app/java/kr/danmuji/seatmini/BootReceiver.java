package kr.danmuji.seatmini;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 시동 후 유닛이 올라오면 위젯을 다시 띄웁니다. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!new Prefs(c).serviceNeeded()) return;
        try {
            c.startService(new Intent(c, OverlayService.class));
        } catch (Exception ignored) {}
    }
}
