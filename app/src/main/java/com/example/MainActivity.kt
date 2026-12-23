package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.app.WorkTilApp
import com.example.app.configureAppCheck
import com.example.ui.WorkTilViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: WorkTilViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase ops.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and launch WorkTil Compose UI.
        enableEdgeToEdge()
        setContent {
            WorkTilApp(viewModel = viewModel)
        }
    }
}
