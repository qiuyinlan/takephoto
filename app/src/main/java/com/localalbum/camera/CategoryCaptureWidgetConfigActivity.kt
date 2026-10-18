package com.localalbum.camera

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class CategoryCaptureWidgetConfigActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val categories = CategoryStore.load(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    CategoryChooser(categories.map { it.name }, ::finishWithCategory)
                }
            }
        }
    }

    private fun finishWithCategory(name: String) {
        CategoryCaptureWidget.saveCategory(this, widgetId, name)
        CategoryCaptureWidget.update(this, AppWidgetManager.getInstance(this), widgetId)
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }
}

@Composable
private fun CategoryChooser(categories: List<String>, onChoose: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("选择拍照分类", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
        LazyColumn {
            items(categories) { name ->
                Text(name, Modifier.fillMaxWidth().clickable { onChoose(name) }.padding(vertical = 16.dp))
            }
        }
    }
}
