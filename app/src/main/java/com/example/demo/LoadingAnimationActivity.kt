package com.example.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class LoadingAnimationActivity : AppCompatActivity() {

    private lateinit var loadingView: LoadingAnimationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading_animation)
        loadingView = findViewById(R.id.loadingView)
    }

    override fun onDestroy() {
        super.onDestroy()
        loadingView.stopAnimation()
    }
}
