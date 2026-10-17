package com.example.demo

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnSoulBall).setOnClickListener {
            startActivity(Intent(this, SoulBallActivity::class.java))
        }
        findViewById<Button>(R.id.btnFloatingBall).setOnClickListener {
            startActivity(Intent(this, FloatingBallActivity::class.java))
        }
        findViewById<Button>(R.id.btnAurora).setOnClickListener {
            startActivity(Intent(this, AuroraActivity::class.java))
        }
        findViewById<Button>(R.id.btnLoading).setOnClickListener {
            startActivity(Intent(this, LoadingAnimationActivity::class.java))
        }
    }
}
