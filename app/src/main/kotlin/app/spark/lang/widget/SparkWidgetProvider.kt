package app.spark.lang.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.room.Room
import app.spark.lang.MainActivity
import app.spark.lang.R
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.data.user.UserDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SparkWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val stats = loadQuickSummary(context)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, buildRemoteViews(context, stats))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadQuickSummary(context: Context): WidgetStats {
        return runCatching {
            val db = Room.databaseBuilder(context, UserDatabase::class.java, "spark_user.db")
                .addMigrations(UserDatabase.MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = false)
                .build()
            val nowMs = System.currentTimeMillis()
            val frDue = db.fsrsDao().getDue("fr", nowMs, 200).size
            val jpDue = db.fsrsDao().getDue("jp", nowMs, 200).size
            val knownTotal = (db.fsrsDao().getAllForLang("fr") + db.fsrsDao().getAllForLang("jp"))
                .count { MemoryBand.fromStability(it.stability) == MemoryBand.KNOWN }
            db.close()
            WidgetStats(due = frDue + jpDue, knownTotal = knownTotal)
        }.getOrDefault(WidgetStats(due = 0, knownTotal = 0))
    }

    private fun buildRemoteViews(context: Context, stats: WidgetStats): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.spark_widget)
        views.setTextViewText(R.id.widget_title, "SPARK · French & Japanese")
        views.setTextViewText(
            R.id.widget_due,
            if (stats.due > 0) "${stats.due} due" else "Ready"
        )
        views.setTextViewText(
            R.id.widget_subtitle,
            if (stats.knownTotal > 0) "${stats.knownTotal} items in long-term memory · ~4 min sprint"
            else "446,020 sentences offline · 10-item sprints"
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_START_SESSION, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            101,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, pi)
        views.setOnClickPendingIntent(R.id.widget_start_btn, pi)
        return views
    }

    private data class WidgetStats(val due: Int, val knownTotal: Int)

    companion object {
        const val EXTRA_START_SESSION = "app.spark.lang.EXTRA_START_SESSION"

        fun requestRefresh(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val cn = ComponentName(context, SparkWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(cn)
            if (ids.isEmpty()) return
            val intent = Intent(context, SparkWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
