package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QiblaCalculator
import com.example.data.WilayaCatalog
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
  wilayaCode: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val wilaya = remember(wilayaCode) { WilayaCatalog.findByCode(wilayaCode) }
  val qiblaBearing = remember(wilaya.code) {
    QiblaCalculator.bearingDegrees(wilaya.lat, wilaya.lon)
  }
  val distance = remember(wilaya.code) { QiblaCalculator.distanceKm(wilaya.lat, wilaya.lon) }

  val context = LocalContext.current
  var azimuth by remember { mutableStateOf<Float?>(null) }

  DisposableEffect(Unit) {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val rotation = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val listener = object : SensorEventListener {
      private val rotationMatrix = FloatArray(9)
      private val orientation = FloatArray(3)

      override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientation)
        val degrees = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
        azimuth = degrees.toFloat()
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }
    if (sm != null && rotation != null) {
      sm.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
    }
    onDispose {
      if (sm != null && rotation != null) sm.unregisterListener(listener)
    }
  }

  // Convert magnetic heading to true heading before pointing the needle.
  val trueAzimuth = azimuth?.let { (it + QiblaCalculator.ALGERIA_DECLINATION_DEG + 360f) % 360f }
  val needleRotation = if (trueAzimuth != null) qiblaBearing.toFloat() - trueAzimuth else qiblaBearing.toFloat()

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(PaddingValues(horizontal = 14.dp, vertical = 10.dp)),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "القبلة من ${wilaya.nameAr}",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "زاوية القبلة من الشمال: ${qiblaBearing.roundToInt()}°  •  المسافة إلى مكة: ${distance.roundToInt()} كم",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary
        val surface = MaterialTheme.colorScheme.surfaceVariant
        val onSurface = MaterialTheme.colorScheme.onSurface
        val description = "بوصلة القبلة، اتجاه القبلة ${qiblaBearing.roundToInt()} درجة من الشمال"

        Box(
          modifier = Modifier
            .size(280.dp)
            .semantics { contentDescription = description }
            .testTag("qibla_compass"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 12.dp.toPx()
            drawCircle(color = surface, radius = radius, center = center)
            drawCircle(color = primary.copy(alpha = 0.5f), radius = radius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))

            // Tick marks every 15 degrees.
            for (i in 0 until 24) {
              val angle = Math.toRadians(i * 15.0)
              val inner = radius * (if (i % 6 == 0) 0.86f else 0.92f)
              val start = Offset(
                center.x + (radius * 0.98f * kotlin.math.sin(angle)).toFloat(),
                center.y - (radius * 0.98f * kotlin.math.cos(angle)).toFloat(),
              )
              val end = Offset(
                center.x + (inner * kotlin.math.sin(angle)).toFloat(),
                center.y - (inner * kotlin.math.cos(angle)).toFloat(),
              )
              drawLine(color = primary.copy(alpha = 0.45f), start = start, end = end, strokeWidth = 2.dp.toPx())
            }
          }

          // Arrow + Kaaba icon rotate together toward Makkah.
          Box(
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer { rotationZ = needleRotation },
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val center = Offset(size.width / 2f, size.height / 2f)
              val radius = size.minDimension / 2f - 12.dp.toPx()
              val tip = Offset(center.x, center.y - radius * 0.78f)
              val baseLeft = Offset(center.x - radius * 0.12f, center.y + radius * 0.10f)
              val baseRight = Offset(center.x + radius * 0.12f, center.y + radius * 0.10f)
              val tail = Offset(center.x, center.y + radius * 0.32f)
              val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(baseRight.x, baseRight.y)
                lineTo(tail.x, tail.y)
                lineTo(baseLeft.x, baseLeft.y)
                close()
              }
              drawPath(path, color = secondary)
              drawLine(color = secondary, start = center, end = tip, strokeWidth = 4.dp.toPx())
              drawCircle(color = primary, radius = 8.dp.toPx(), center = center)
            }
            Icon(
              painter = painterResource(R.drawable.ic_kaaba),
              contentDescription = "الكعبة",
              tint = Color.Unspecified,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .size(38.dp),
            )
          }
        }

        Text(
          text = if (azimuth == null) "البوصلة غير متوفرة على هذا الجهاز، استخدم الزاوية أعلاه."
          else "اتجاه هاتفك الآن: ${trueAzimuth!!.roundToInt()}°  —  أدر الهاتف حتى يشير السهم الذهبي إلى الأعلى.",
          style = MaterialTheme.typography.bodyLarge,
          color = onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("qibla_heading_text"),
        )
        Text(
          text = "للحصول على دقة أفضل: ابتعد عن المعادن، وحرّك الهاتف على شكل 8 لمعايرة البوصلة.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
      OutlinedButton(onClick = onBack, modifier = Modifier.testTag("qibla_back_button")) {
        Text("رجوع")
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}
