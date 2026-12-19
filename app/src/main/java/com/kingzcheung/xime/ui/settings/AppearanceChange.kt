package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.widget.Toast
import com.kingzcheung.xime.util.FileLogger

/** 外观类设置改动的统一兜底：失败时记日志并提示，不写半截状态。 */
internal fun changeAppearance(context: Context, onChanged: () -> Unit, change: () -> Unit) {
    try { change(); onChanged() } catch (e: RuntimeException) {
        FileLogger.e("Appearance", "Appearance change failed", e)
        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "外观切换失败，未保存此次选择，请重试", Toast.LENGTH_LONG).show()
    }
}
