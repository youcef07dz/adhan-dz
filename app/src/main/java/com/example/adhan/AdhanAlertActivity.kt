package com.example.adhan

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AdhanAlgeriaTheme

class AdhanAlertActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    showOverLockscreen()
    val prayerName = intent?.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME) ?: "الصلاة"
    val isTest = intent?.getBooleanExtra(AdhanPlaybackService.EXTRA_IS_TEST, false) ?: false
    val title = if (isTest) "تجربة صوت المؤذن" else "حان الآن وقت أذان $prayerName"
    setContent {
      AdhanAlgeriaTheme() {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0D3B2E)) {
          Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("الله أكبر", color = Color(0xFFE6C76A), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("أذان الجزائر", color = Color(0xFFB7D7CC), fontSize = 16.sp)
            Spacer(Modifier.height(48.dp))
            Button(
              onClick = { AdhanPlaybackService.stop(this@AdhanAlertActivity); finishAndRemoveTask() },
              modifier = Modifier.fillMaxWidth().height(72.dp),
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B), contentColor = Color.White)
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(32.dp))
              Spacer(Modifier.size(12.dp))
              Text("إيقاف الأذان", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Text("اضغط الزر لإيقاف الأذان وإغلاق النافذة", color = Color(0xFFB7D7CC), fontSize = 13.sp)
          }
        }
      }
    }
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    if (event.action == KeyEvent.ACTION_DOWN &&
      (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
    ) {
      AdhanPlaybackService.stop(this)
      finishAndRemoveTask()
      return true
    }
    return super.dispatchKeyEvent(event)
  }

  private fun showOverLockscreen() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
      val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
      km.requestDismissKeyguard(this, null)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
      )
    }
  }
}
