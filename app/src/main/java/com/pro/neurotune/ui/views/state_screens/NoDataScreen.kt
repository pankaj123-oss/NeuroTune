package com.pro.neurotune.ui.views.state_screens

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pro.neurotune.R


@Composable
fun NoDataScreen(modifier: Modifier = Modifier,
                 message: String = "No songs found",
                 onRetry:() -> Unit) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
//            Icon(
//                imageVector = Icons.Default.PlayArrow,
//                contentDescription = null,
//                modifier = Modifier.size(72.dp),
//                tint = MaterialTheme.colorScheme.onSurfaceVariant
//            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                onRetry()
                Log.d("Logger For Retry Button = ", message)

            }) {
                Text("Retry")
            }
        }
    }
}
