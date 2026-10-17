package com.example.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class AuroraActivity : AppCompatActivity() {

    private lateinit var auroraView: AuroraView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_aurora)
        auroraView = findViewById(R.id.auroraView)
    }

    override fun onDestroy() {
        super.onDestroy()
        auroraView.stopAnimation()
    }
}
