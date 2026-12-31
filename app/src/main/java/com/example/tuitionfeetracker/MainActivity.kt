package com.example.tuitionfeetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.tuitionfeetracker.navigation.TuitionFeeTrackerRoot
import com.example.tuitionfeetracker.ui.theme.TuitionFeeTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TuitionFeeTrackerApp
        setContent {
            TuitionFeeTrackerTheme {
                TuitionFeeTrackerRoot(app = app)
            }
        }
    }
}
