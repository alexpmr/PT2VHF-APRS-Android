package com.pt2vhf.aprs.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.pt2vhf.aprs.BuildConfig
import com.pt2vhf.aprs.UiText
import com.pt2vhf.aprs.core.BuildDate

/** Texto da versão com a data do build ao lado, entre parênteses e em fonte menor. */
@Composable
internal fun VersionText(text: String, fontSize: TextUnit, color: Color = Color.Unspecified) {
    val date = BuildDate.label(BuildConfig.BUILD_DATE, UiText.locale())
    Text(buildAnnotatedString {
        append(text)
        if (date.isNotEmpty()) withStyle(SpanStyle(fontSize = (fontSize.value * 0.78f).sp)) { append(" ($date)") }
    }, color = color, fontSize = fontSize)
}
