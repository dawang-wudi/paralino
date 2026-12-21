package app.paralino.core.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.paralino.core.utils.LoveCounter

private val loveRed = Color(0xFFF0506E)
private val loveRedSoft = Color(0xFFFFE4EA)

/** lite: 主界面顶部悬浮胶囊「♥ 在一起的第 N 天」 */
@Composable
fun LoveCounterPill(modifier: Modifier = Modifier) {
    val day = LoveCounter.dayNumber()
    Row(
        modifier = modifier
            .dropShadow(
                shape = RoundedCornerShape(percent = 50),
                shadow = Shadow(
                    radius = 16.dp,
                    color = MaterialTheme.colors.onBackground.copy(alpha = 0.18f)
                )
            )
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colors.surface)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("♥", color = loveRed, fontSize = 14.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            text = "在一起的第 $day 天",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colors.onSurface
        )
    }
}

/** lite: 底部卡片头部「♥ 在一起的第 N 天 / 2025.09.08」 */
@Composable
fun LoveCounterCard(modifier: Modifier = Modifier) {
    val day = LoveCounter.dayNumber()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colors.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(loveRedSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("♥", color = loveRed, fontSize = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "在一起的第 $day 天",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = LoveCounter.startDateText,
                fontSize = 11.sp,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.55f)
            )
        }
    }
}
