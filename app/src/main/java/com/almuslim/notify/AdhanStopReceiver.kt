package com.almuslim.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * زرار «إيقاف» فى الإشعار ومسح الإشعار.
 *
 * بيتنادى كـbroadcast مش كخدمة، عشان يشتغل حتى لو الخدمة مش شغالة أو أندرويد رفض تشغيلها،
 * وبيسيب الإشعار يتشال فورًا من القائمة.
 */
class AdhanStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AdhanPlayer.stop(context)
    }
}
