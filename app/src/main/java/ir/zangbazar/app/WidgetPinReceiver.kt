package ir.zangbazar.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class WidgetPinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Toast.makeText(
            context,
            "ویجت زنگ بازار با موفقیت اضافه شد",
            Toast.LENGTH_LONG
        ).show()
    }
}
