package rs.ruffle

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Centered current-time label (HH:mm), refreshed aligned to each minute boundary.
 * Pass an explicit [color] on dark/light backgrounds as needed.
 */
@Composable
fun CurrentTime(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val t = LocalTime.now()
            now = t
            // Sleep until the next minute boundary.
            val delayMs = (60 - t.second) * 1000L - t.nano / 1_000_000L
            delay(delayMs.coerceAtLeast(1L))
        }
    }
    Text(
        text = TIME_FORMAT.format(now),
        modifier = modifier,
        color = color,
        fontSize = 15.sp
    )
}

/** Default time color for the light-themed Compose screens. */
@Composable
fun watchTimeColor(): Color = MaterialTheme.colorScheme.onBackground
