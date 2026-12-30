package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChestLogEntity
import com.example.data.OwnedItemEntity
import com.example.data.OwnedRareItemEntity
import com.example.data.PlayerProfileEntity
import com.example.game.model.ItemId
import com.example.game.model.ItemRarity
import com.example.game.model.formatRupiah
import com.example.game.rare.ChestRewardOutcome
import com.example.game.rare.MysteryChestEngine
import com.example.game.rare.RareItemId
import com.example.game.rare.RareShopTab
import com.example.ui.components.ModernItemIcon
import com.example.ui.components.RareItemIcon
import com.example.ui.components.RareSkillPreviewCanvas
import com.example.ui.theme.ArcadeNavyCard
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun RareShopScreen(
  profile: PlayerProfileEntity,
  ownedArenaItems: List<OwnedItemEntity>,
  ownedRareItems: List<OwnedRareItemEntity>,
  chestLogs: List<ChestLogEntity>,
  lastChestOutcome: ChestRewardOutcome?,
  onBuyArenaItem: (ItemId) -> Unit,
  onBuyRareItem: (RareItemId) -> Unit,
  onEquipRareItem: (RareItemId) -> Unit,
  onOpenChest: () -> Unit,
  onDismissChest: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  var selectedTab by remember { mutableStateOf(RareShopTab.ALL) }
  var previewItem by remember { mutableStateOf<RareItemId?>(null) }

  val ownedRareMap = ownedRareItems.filter { it.unlocked }.associateBy { it.itemId }
  val ownedArenaMap = ownedArenaItems.associateBy { it.itemId }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(
      title = "Toko Item Langka",
      bankBalance = profile.bankBalance,
      onBack = onBack,
    )

    // Scrollable modern category tabs
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(bottom = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RareShopTab.entries.forEach { tab ->
        FilterChip(
          selected = selectedTab == tab,
          onClick = { selectedTab = tab },
          label = { Text(tab.label, maxLines = 1) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = GoldSecondary,
            selectedLabelColor = TextDark,
            containerColor = ArcadeNavyCard,
            labelColor = TextSecondary,
          ),
          modifier = Modifier.testTag("shop_tab_${tab.name.lowercase()}"),
        )
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 26.dp),
    ) {
      when (selectedTab) {
        RareShopTab.ALL, RareShopTab.LEGENDARY, RareShopTab.MYTHIC, RareShopTab.DIVINE, RareShopTab.FORBIDDEN -> {
          val filtered = when (selectedTab) {
            RareShopTab.LEGENDARY -> RareItemId.shopVisible.filter { it.rarity == ItemRarity.LEGENDARY }
            RareShopTab.MYTHIC -> RareItemId.shopVisible.filter { it.rarity == ItemRarity.MYTHIC }
            RareShopTab.DIVINE -> RareItemId.shopVisible.filter { it.rarity == ItemRarity.DIVINE }
            RareShopTab.FORBIDDEN -> RareItemId.shopVisible.filter { it.rarity == ItemRarity.FORBIDDEN }
            else -> RareItemId.shopVisible
          }
          items(filtered, key = { it.name }) { item ->
            val owned = item.name in ownedRareMap
            val equipped = profile.activeRareSkillId == item.name
            RareItemShopCard(
              item = item,
              owned = owned,
              equipped = equipped,
              canAfford = profile.bankBalance >= item.price,
              onPreview = { previewItem = item },
              onBuy = { onBuyRareItem(item) },
              onEquip = { onEquipRareItem(item) },
            )
          }
        }

        RareShopTab.CHEST -> {
          item {
            MysteryChestPanel(
              bankBalance = profile.bankBalance,
              totalOpened = profile.totalChestsOpened,
              onOpenChest = onOpenChest,
            )
          }
          if (chestLogs.isNotEmpty()) {
            item {
              Text(
                "Riwayat Pembukaan Terakhir",
                style = MaterialTheme.typography.titleMedium,
                color = GoldBright,
                modifier = Modifier.padding(top = 6.dp),
              )
            }
            items(chestLogs) { log ->
              val r = runCatching { ItemRarity.valueOf(log.rarityName) }.getOrDefault(ItemRarity.COMMON)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavyCard,
                border = BorderStroke(1.dp, Color(r.badgeHex).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(color = Color(r.badgeHex).copy(alpha = 0.22f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                      r.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color(r.badgeHex),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    log.rewardTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  if (log.coinRebate > 0L) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      "+${formatRupiah(log.coinRebate)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = EmeraldBright,
                    )
                  }
                }
              }
            }
          }
        }

        RareShopTab.COLLECTION -> {
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
              border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  "Koleksi Saya: ${ownedRareMap.size}/${RareItemId.entries.size}",
                  style = MaterialTheme.typography.titleMedium,
                  color = EmeraldBright,
                )
                Text(
                  "Total belanja langka: ${formatRupiah(profile.totalRareSpent)} • Peti dibuka: ${profile.totalChestsOpened} • Skill dipakai: ${profile.totalRareSkillsUsed}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
          }
          val ownedList = RareItemId.entries.filter { it.name in ownedRareMap }
          if (ownedList.isEmpty()) {
            item {
              Text(
                "Belum ada item langka. Kumpulkan koin, beli di Toko, atau coba Mystery Chest!",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 12.dp),
              )
            }
          }
          items(ownedList, key = { it.name }) { item ->
            RareItemShopCard(
              item = item,
              owned = true,
              equipped = profile.activeRareSkillId == item.name,
              canAfford = true,
              onPreview = { previewItem = item },
              onBuy = {},
              onEquip = { onEquipRareItem(item) },
            )
          }
          // Hidden secret item clue cards
          items(RareItemId.secretItems.filter { it.name !in ownedRareMap }, key = { "secret_${it.name}" }) { secret ->
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0E2E)),
              border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF3B0764)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Filled.Lock, contentDescription = "Item Rahasia", tint = GoldBright)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text("??? (ITEM RAHASIA)", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFCA5A5))
                  Text(
                    "Petunjuk: ${secret.secretHint}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
              }
            }
          }
        }

        RareShopTab.ARENA_ITEMS -> {
          items(ItemId.entries, key = { it.name }) { item ->
            val owned = ownedArenaMap[item.name]?.count ?: 0
            val rarityColor = Color(item.rarity.badgeHex)
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
              border = BorderStroke(1.2.dp, rarityColor.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.radialGradient(listOf(Color(item.iconHex).copy(alpha = 0.28f), ArcadeNavyDeep))),
                  contentAlignment = Alignment.Center,
                ) {
                  ModernItemIcon(item = item, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                  Text(
                    "CD ${item.cooldownSec}s • Dimiliki: $owned",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = { onBuyArenaItem(item) },
                  enabled = profile.bankBalance >= item.price,
                  colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
                  modifier = Modifier.testTag("buy_${item.name.lowercase()}"),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                  Text(formatRupiah(item.price), style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }
    }
  }

  // Animated Skill Preview Modal
  previewItem?.let { item ->
    AlertDialog(
      onDismissRequest = { previewItem = null },
      containerColor = ArcadeNavyCard,
      title = {
        Text(
          item.title,
          style = MaterialTheme.typography.headlineSmall,
          color = Color(item.rarity.badgeHex),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RareSkillPreviewCanvas(
            item = item,
            modifier = Modifier
              .fillMaxWidth()
              .height(170.dp),
          )
          Surface(color = Color(item.rarity.badgeHex).copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
            Text(
              "${item.rarity.label.uppercase()} • \"${item.comicCallout}\"",
              style = MaterialTheme.typography.labelLarge,
              color = Color(item.rarity.badgeHex),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Text(
            item.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
          )
          Text(
            if (item.isPassiveOncePerMatch) "Pasif 1x per pertandingan • Counter: ${item.counterHint}"
            else "CD ${item.cooldownSec}s • Dur ${item.durationSec}s • Counter: ${item.counterHint}",
            style = MaterialTheme.typography.labelSmall,
            color = CyanAccent,
            textAlign = TextAlign.Center,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { previewItem = null }) {
          Text("TUTUP", color = GoldBright)
        }
      },
    )
  }

  // Dramatic Mystery Chest Reveal Dialog
  lastChestOutcome?.let { out ->
    val rColor = Color(out.rarity.badgeHex)
    AlertDialog(
      onDismissRequest = onDismissChest,
      containerColor = Color(0xFF14122B),
      title = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          Text(
            out.rarity.label.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = rColor,
          )
          Text(
            out.summaryTitle,
            style = MaterialTheme.typography.titleLarge,
            color = GoldBright,
            textAlign = TextAlign.Center,
          )
        }
      },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (out.rareItem != null) {
            RareSkillPreviewCanvas(
              item = out.rareItem,
              modifier = Modifier
                .fillMaxWidth()
                .height(155.dp),
            )
          }
          Text(
            out.summaryDetail,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
          )
          if (out.coinRebate > 0L) {
            Surface(color = EmeraldPrimary.copy(alpha = 0.22f), shape = RoundedCornerShape(10.dp)) {
              Text(
                "Bonus Koin: +${formatRupiah(out.coinRebate)}",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldBright,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = onDismissChest,
          colors = ButtonDefaults.buttonColors(containerColor = rColor, contentColor = Color.White),
          modifier = Modifier.testTag("chest_reveal_ok"),
        ) {
          Text("MANTAP!", fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun RareItemShopCard(
  item: RareItemId,
  owned: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  onPreview: () -> Unit,
  onBuy: () -> Unit,
  onEquip: () -> Unit,
) {
  val rarityColor = Color(item.rarity.badgeHex)
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
    border = BorderStroke(if (equipped) 2.2.dp else 1.2.dp, if (equipped) EmeraldBright else rarityColor.copy(alpha = 0.65f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.radialGradient(listOf(rarityColor.copy(alpha = 0.34f), ArcadeNavyDeep))),
          contentAlignment = Alignment.Center,
        ) {
          RareItemIcon(item = item, modifier = Modifier.size(46.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              item.title,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(color = rarityColor.copy(alpha = 0.22f), shape = RoundedCornerShape(8.dp)) {
              Text(
                item.rarity.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = rarityColor,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text(
            if (item.isPassiveOncePerMatch) "Pasif 1x/match • Counter: ${item.counterHint}"
            else "CD ${item.cooldownSec}s • Dur ${item.durationSec}s • \"${item.comicCallout}\"",
            style = MaterialTheme.typography.labelSmall,
            color = CyanAccent,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onPreview,
          border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.7f)),
          modifier = Modifier.weight(0.9f),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = "Preview", tint = rarityColor, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Preview", color = rarityColor, maxLines = 1)
        }
        if (owned) {
          Button(
            onClick = onEquip,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (equipped) EmeraldPrimary else GoldSecondary,
              contentColor = TextDark,
            ),
            modifier = Modifier
              .weight(1.2f)
              .testTag("equip_rare_${item.name.lowercase()}"),
          ) {
            Text(if (equipped) "DIPAKAI ✓" else "PAKAI SKILL", maxLines = 1, fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = onBuy,
            enabled = canAfford && !item.isSecret,
            colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
            modifier = Modifier
              .weight(1.2f)
              .testTag("buy_rare_${item.name.lowercase()}"),
          ) {
            Text(formatRupiah(item.price), maxLines = 1, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun MysteryChestPanel(
  bankBalance: Long,
  totalOpened: Int,
  onOpenChest: () -> Unit,
) {
  val inf = rememberInfiniteTransition(label = "chest_bob")
  val wobble by inf.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
    label = "wobble",
  )
  val pulse by inf.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.1f,
    animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
    label = "pulse",
  )

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF171636)),
    border = BorderStroke(1.8.dp, GoldBright.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("MYSTERY CHEST 7-RARITY", style = MaterialTheme.typography.titleLarge, color = GoldBright)
      Canvas(modifier = Modifier.size(116.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.38f
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.42f), Color(0xFFEC4899).copy(alpha = 0.16f), Color.Transparent)),
          radius = r * 1.65f * pulse,
          center = c,
        )
        rotate(wobble, pivot = c) {
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF9333EA), Color(0xFF4C1D95))),
            topLeft = Offset(c.x - r * 0.9f, c.y - r * 0.65f),
            size = Size(r * 1.8f, r * 1.3f),
            cornerRadius = CornerRadius(12f, 12f),
          )
          drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))),
            topLeft = Offset(c.x - r * 0.9f, c.y - r * 0.65f),
            size = Size(r * 1.8f, r * 1.3f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 7f),
          )
          drawLine(Color(0xFFFBBF24), Offset(c.x - r * 0.9f, c.y - r * 0.05f), Offset(c.x + r * 0.9f, c.y - r * 0.05f), strokeWidth = 6f)
          drawRoundRect(Color(0xFFFEF08A), Offset(c.x - 10f, c.y - 12f), Size(20f, 24f), CornerRadius(5f, 5f))
        }
      }
      Text(
        "100% koin virtual offline • Tidak ada uang sungguhan!",
        style = MaterialTheme.typography.labelSmall,
        color = CyanAccent,
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = onOpenChest,
        enabled = bankBalance >= MysteryChestEngine.CHEST_PRICE,
        colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("open_mystery_chest_button"),
      ) {
        Text(
          "BUKA PETI (${formatRupiah(MysteryChestEngine.CHEST_PRICE)})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      Text(
        "Peluang Transparan (Total Dibuka: $totalOpened)",
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        MysteryChestEngine.transparentOdds.forEach { (rarity, pct) ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(rarity.label, style = MaterialTheme.typography.labelSmall, color = Color(rarity.badgeHex), fontWeight = FontWeight.Bold)
            Text(String.format("%.1f%%", pct), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
          }
        }
      }
      Text(
        "Item duplikat otomatis diganti cashback koin (Rp12.000–Rp38.000, anti-eksploitasi).",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
