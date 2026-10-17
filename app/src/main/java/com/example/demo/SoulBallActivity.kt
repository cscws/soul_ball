package com.example.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class SoulBallActivity : AppCompatActivity() {

    private lateinit var soulSphere: SoulSphereView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_soul_ball)
        soulSphere = findViewById(R.id.soulSphere)
    }

    override fun onDestroy() {
        super.onDestroy()
        soulSphere.stopAnimation()
    }
}
