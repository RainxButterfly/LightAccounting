/*
 * 轻账 - 本地记账应用
 *
 * 作者: StarLeaf·Roxy (星河一叶Roxy)
 * 邮箱: ck_xuv@vip.qq.com
 * 日期: 2026-12-30
 * 协议: Apache License 2.0
 *
 * 文件: CategoryIcons.kt
 * 说明: 分类图标与名称映射
 */

package com.starleaf.qingzhang.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.starleaf.qingzhang.data.TxnKind

object CategoryIcons {

    val expenseKeys = listOf(
        "restaurant", "coffee", "fastfood", "bus", "car", "train",
        "shopping", "basket", "clothes", "movie", "game", "music",
        "medical", "school", "book", "house", "phone", "water", "bolt",
        "gift", "pets", "flight", "hotel", "fitness", "spa", "more"
    )

    val incomeKeys = listOf(
        "salary", "award", "parttime", "invest", "redpacket", "refund", "more_income"
    )

    val keys: List<String> = expenseKeys + incomeKeys

    fun keysFor(kind: TxnKind): List<String> =
        if (kind == TxnKind.INCOME) incomeKeys else expenseKeys

    fun defaultKey(kind: TxnKind): String =
        if (kind == TxnKind.INCOME) "more_income" else "more"

    fun icon(key: String): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "coffee" -> Icons.Rounded.LocalCafe
        "fastfood" -> Icons.Rounded.Fastfood
        "bus" -> Icons.Rounded.DirectionsBus
        "car" -> Icons.Rounded.DirectionsCar
        "train" -> Icons.Rounded.Train
        "shopping" -> Icons.Rounded.ShoppingBag
        "basket" -> Icons.Rounded.ShoppingBasket
        "clothes" -> Icons.Rounded.Checkroom
        "movie" -> Icons.Rounded.Movie
        "game" -> Icons.Rounded.SportsEsports
        "music" -> Icons.Rounded.MusicNote
        "medical" -> Icons.Rounded.MedicalServices
        "school" -> Icons.Rounded.School
        "book" -> Icons.AutoMirrored.Rounded.MenuBook
        "house" -> Icons.Rounded.Home
        "phone" -> Icons.Rounded.Smartphone
        "water" -> Icons.Rounded.WaterDrop
        "bolt" -> Icons.Rounded.Bolt
        "gift" -> Icons.Rounded.CardGiftcard
        "pets" -> Icons.Rounded.Pets
        "flight" -> Icons.Rounded.Flight
        "hotel" -> Icons.Rounded.Hotel
        "fitness" -> Icons.Rounded.FitnessCenter
        "spa" -> Icons.Rounded.Spa
        "more" -> Icons.Rounded.MoreHoriz
        "salary" -> Icons.Rounded.Payments
        "award" -> Icons.Rounded.EmojiEvents
        "parttime" -> Icons.Rounded.Work
        "invest" -> Icons.AutoMirrored.Rounded.TrendingUp
        "redpacket" -> Icons.Rounded.Redeem
        "refund" -> Icons.Rounded.Replay
        "more_income" -> Icons.Rounded.Paid
        "receipt" -> Icons.AutoMirrored.Rounded.ReceiptLong
        else -> Icons.Rounded.Category
    }

    fun label(key: String): String = when (key) {
        "restaurant" -> "餐饮"
        "coffee" -> "咖啡"
        "fastfood" -> "快餐"
        "bus" -> "交通"
        "car" -> "打车"
        "train" -> "火车"
        "shopping" -> "购物"
        "basket" -> "日用"
        "clothes" -> "服饰"
        "movie" -> "娱乐"
        "game" -> "游戏"
        "music" -> "音乐"
        "medical" -> "医疗"
        "school" -> "教育"
        "book" -> "图书"
        "house" -> "住房"
        "phone" -> "通讯"
        "water" -> "水费"
        "bolt" -> "电费"
        "gift" -> "人情"
        "pets" -> "宠物"
        "flight" -> "旅行"
        "hotel" -> "住宿"
        "fitness" -> "运动"
        "spa" -> "美容"
        "more" -> "其他支出"
        "salary" -> "工资"
        "award" -> "奖金"
        "parttime" -> "兼职"
        "invest" -> "理财"
        "redpacket" -> "红包"
        "refund" -> "退款"
        "more_income" -> "其他收入"
        "receipt" -> "账单"
        else -> "分类"
    }
}
