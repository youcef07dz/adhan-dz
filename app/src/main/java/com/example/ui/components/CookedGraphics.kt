package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Lightweight pre-baked ("cooked") image-backed primary button.
 * Avoids runtime gradient brushes, Canvas passes, and elevation shadow layers on low-end GPUs.
 */
@Composable
fun CookedPrimaryButton(
  text: String,
  isEmerald: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  @DrawableRes iconRes: Int? = null,
  iconVector: ImageVector? = null,
) {
  val bgRes = if (isEmerald) R.drawable.bg_btn_emerald else R.drawable.bg_btn_minimal
  val shape = RoundedCornerShape(50)

  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .clip(shape)
      .clickable(enabled = enabled, onClick = onClick)
      .alpha(if (enabled) 1f else 0.55f),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = bgRes),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.matchParentSize(),
    )
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (iconRes != null) {
        Icon(
          painter = painterResource(id = iconRes),
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      } else if (iconVector != null) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
