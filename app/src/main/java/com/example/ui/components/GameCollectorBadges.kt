package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme

private val PlayingBlue = Color(0xFF2563EB)
private val MasteredPurple = Color(0xFF9333EA)
private val AbandonedSlate = Color(0xFF64748B)
private val LoanedOrange = Color(0xFFEA580C)

fun getPlayStatusColor(status: PlayStatus): Color = when (status) {
    PlayStatus.NONE -> AbandonedSlate
    PlayStatus.TO_PLAY -> BrandPrimary
    PlayStatus.PLAYING -> PlayingBlue
    PlayStatus.COMPLETED -> EmeraldMint
    PlayStatus.MASTERED -> MasteredPurple
    PlayStatus.ABANDONED -> AbandonedSlate
}

@Composable
fun PlayStatusPill(
    status: PlayStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (status == PlayStatus.NONE) return
    val color = getPlayStatusColor(status)
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(5.dp),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 6.dp,
                vertical = if (compact) 1.dp else 2.dp
            )
        )
    }
}

@Composable
fun LoanedBadge(
    loanedTo: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val textColor = if (isDark) Color(0xFFFB923C) else LoanedOrange
    Surface(
        color = LoanedOrange.copy(alpha = 0.15f),
        shape = RoundedCornerShape(5.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(if (compact) 11.dp else 12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (compact) "Prêté" else "Prêté à $loanedTo",
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ForSaleBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val textColor = if (isDark) AmberGold else AmberGoldDarkText
    Surface(
        color = AmberGold.copy(alpha = 0.18f),
        shape = RoundedCornerShape(5.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Sell,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(if (compact) 10.dp else 11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (compact) "À vendre" else "À vendre / Échanger",
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SoldBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(5.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(if (compact) 10.dp else 11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "Vendu",
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}
