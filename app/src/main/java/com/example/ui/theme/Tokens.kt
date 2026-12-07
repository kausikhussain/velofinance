package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

object VeloSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
    val minTouchTarget = 48.dp
    val screenHorizontal = 20.dp
    val maxContentWidth = 600.dp
}

object VeloRadius {
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val pill = 999.dp
}

object CategoryVisuals {
    fun iconFor(category: String): ImageVector {
        return when (category.trim().lowercase()) {
            "food & dining", "food", "dining", "groceries" -> Icons.Rounded.Restaurant
            "transport", "travel", "commute" -> Icons.Rounded.DirectionsCar
            "housing & rent", "rent", "housing" -> Icons.Rounded.Home
            "utilities", "bills" -> Icons.Rounded.Bolt
            "education", "books", "scholarship" -> Icons.Rounded.School
            "shopping" -> Icons.Rounded.ShoppingBag
            "entertainment" -> Icons.Rounded.Movie
            "health", "medical" -> Icons.Rounded.Favorite
            "subscriptions" -> Icons.Rounded.Subscriptions
            "pocket money", "allowance" -> Icons.Rounded.AccountBalanceWallet
            "salary", "freelance" -> Icons.Rounded.Work
            "investments" -> Icons.Rounded.TrendingUp
            "gift" -> Icons.Rounded.CardGiftcard
            "refund" -> Icons.Rounded.Replay
            else -> Icons.Rounded.Category
        }
    }
}
