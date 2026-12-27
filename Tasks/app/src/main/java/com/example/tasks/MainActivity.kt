package com.example.tasks

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.tasks.ui.TasksApp
import com.example.tasks.ui.theme.TasksTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    /**
     * Приложение русскоязычное, поэтому его Material-компоненты (например,
     * календарь DatePicker) не должны зависеть от системной локали телефона.
     */
    override fun attachBaseContext(newBase: Context) {
        val locale = Locale.forLanguageTag("ru-RU")
        Locale.setDefault(locale)
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TasksTheme {
                TasksApp()
            }
        }
    }
}
