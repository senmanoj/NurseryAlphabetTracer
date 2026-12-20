package com.nursery.littletracer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<MaterialCardView>(R.id.cardUpper).setOnClickListener {
            openTracing("UPPER")
        }

        findViewById<MaterialCardView>(R.id.cardLower).setOnClickListener {
            openTracing("LOWER")
        }

        findViewById<MaterialCardView>(R.id.cardNumbers).setOnClickListener {
            openTracing("NUMBERS")
        }
    }

    private fun openTracing(category: String) {
        val intent = Intent(this, TracingActivity::class.java)
        intent.putExtra("CATEGORY", category)
        startActivity(intent)
    }
}
