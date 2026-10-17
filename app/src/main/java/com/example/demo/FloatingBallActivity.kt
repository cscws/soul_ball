package com.example.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class FloatingBallActivity : AppCompatActivity() {

    private lateinit var floatingBall: FloatingBallView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_floating_ball)
        floatingBall = findViewById(R.id.floatingBall)
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingBall.stopAnimation()
    }
}
