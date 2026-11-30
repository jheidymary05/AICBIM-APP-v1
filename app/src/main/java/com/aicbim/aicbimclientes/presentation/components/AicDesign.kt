package com.aicbim.aicbimclientes.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicbim.aicbimclientes.ui.theme.AicBorderStrong
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicNavyTealMid
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealLight

val AicBrandGradient: List<Color> = listOf(AicNavy, AicNavyTealMid, AicTeal)

fun Modifier.aicTopAccent(height: Dp = 4.dp): Modifier = this.drawBehind {
    drawRect(
        brush = Brush.horizontalGradient(AicBrandGradient),
        size = Size(size.width, height.toPx())
    )
}

@Composable
fun aicFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AicTeal,
    unfocusedBorderColor = AicBorderStrong,
    errorBorderColor = AicCritical,
    cursorColor = AicTeal,
    focusedContainerColor = AicSurface,
    unfocusedContainerColor = AicSurface
)

@Composable
fun AicScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AicTealLight)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = subtitle.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AicTealLight,
                letterSpacing = 0.8.sp
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = title,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}