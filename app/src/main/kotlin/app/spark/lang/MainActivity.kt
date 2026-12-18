package app.spark.lang

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.ui.SparkRoot
import app.spark.lang.ui.SparkViewModel
import app.spark.lang.ui.setSparkContent
import app.spark.lang.widget.SparkWidgetProvider
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: SparkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleWidgetIntent(intent)
        setSparkContent {
            SparkRoot(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(SparkWidgetProvider.EXTRA_START_SESSION, false) == true) {
            viewModel.startSprint(PracticeKind.TODAY_MIX)
        }
    }
}
