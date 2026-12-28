package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.crossIcon.animate().alpha(1f).scaleX(1.08f).scaleY(1.08f)
            .setDuration(900).setInterpolator(OvershootInterpolator()).start()
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 2500)
    }
}
