package com.spendly.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.ui.graphics.vector.ImageVector
import com.spendly.app.data.AccountType

object AppIcons {
    val categoryIcons: Map<String, ImageVector> = linkedMapOf(
        "receipt" to Icons.AutoMirrored.Rounded.ReceiptLong,
        "restaurant" to Icons.Rounded.Restaurant,
        "fastfood" to Icons.Rounded.Fastfood,
        "coffee" to Icons.Rounded.Coffee,
        "cart" to Icons.Rounded.ShoppingCart,
        "bag" to Icons.Rounded.LocalMall,
        "car" to Icons.Rounded.DirectionsCar,
        "bus" to Icons.Rounded.DirectionsBus,
        "fuel" to Icons.Rounded.LocalGasStation,
        "flight" to Icons.Rounded.Flight,
        "home" to Icons.Rounded.Home,
        "building" to Icons.Rounded.Apartment,
        "bulb" to Icons.Rounded.Lightbulb,
        "bolt" to Icons.Rounded.ElectricBolt,
        "wifi" to Icons.Rounded.Wifi,
        "phone" to Icons.Rounded.PhoneAndroid,
        "health" to Icons.Rounded.LocalHospital,
        "fitness" to Icons.Rounded.FitnessCenter,
        "spa" to Icons.Rounded.Spa,
        "school" to Icons.Rounded.School,
        "game" to Icons.Rounded.SportsEsports,
        "movie" to Icons.Rounded.Movie,
        "sub" to Icons.Rounded.Subscriptions,
        "clothes" to Icons.Rounded.Checkroom,
        "kid" to Icons.Rounded.ChildCare,
        "pet" to Icons.Rounded.Pets,
        "gift" to Icons.Rounded.Redeem,
        "cake" to Icons.Rounded.Cake,
        "charity" to Icons.Rounded.VolunteerActivism,
        "repair" to Icons.Rounded.Build,
        "work" to Icons.Rounded.Work,
        "savings" to Icons.Rounded.Savings,
        "invest" to Icons.AutoMirrored.Rounded.TrendingUp,
        "refund" to Icons.Rounded.Undo,
        "card" to Icons.Rounded.CreditCard,
        "cash" to Icons.Rounded.Payments,
        "info" to Icons.Rounded.Info,
    )

    fun category(key: String?): ImageVector = categoryIcons[key] ?: Icons.Rounded.Info

    fun account(type: AccountType): ImageVector = when (type) {
        AccountType.BANK -> Icons.Rounded.AccountBalance
        AccountType.CASH -> Icons.Rounded.Payments
        AccountType.WALLET -> Icons.Rounded.AccountBalanceWallet
        AccountType.CREDIT_CARD -> Icons.Rounded.CreditCard
        AccountType.INVESTMENT -> Icons.AutoMirrored.Rounded.TrendingUp
    }
}
