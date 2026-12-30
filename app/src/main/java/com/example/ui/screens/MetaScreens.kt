package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyProgressEntity
import com.example.data.GameRepository
import com.example.data.MatchHistoryEntity
import com.example.data.OwnedItemEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RivalRecordEntity
import com.example.game.model.ControlScheme
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.ItemCombo
import com.example.game.model.ItemId
import com.example.game.model.formatRupiah
import com.example.ui.components.ModernCosmeticSwatch
import com.example.ui.components.ModernItemIcon
import com.example.ui.theme.ArcadeNavyBorder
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

@Composable
fun ShopScreen(
  profile: PlayerProfileEntity,
  ownedItems: List<OwnedItemEntity>,
  onBuy: (ItemId) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  val ownedMap = ownedItems.associateBy { it.itemId }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Toko Item Kocak", bankBalance = profile.bankBalance, onBack = onBack)

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      items(ItemId.entries) { item ->
        val owned = ownedMap[item.name]?.count ?: 0
        val rarityColor = Color(item.rarity.badgeHex)
        val iconColor = Color(item.iconHex)
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(1.2.dp, rarityColor.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                  androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(iconColor.copy(alpha = 0.28f), ArcadeNavyDeep),
                  ),
                ),
              contentAlignment = Alignment.Center,
            ) {
              ModernItemIcon(
                item = item,
                modifier = Modifier.size(42.dp),
              )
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
                Surface(color = rarityColor.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                  Text(
                    item.rarity.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = rarityColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                "CD ${item.cooldownSec}s • Dur ${item.durationSec}s • Dimiliki: $owned • Counter: ${item.counterHint}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccent,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onBuy(item) },
              enabled = profile.bankBalance >= item.price,
              colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
              shape = RoundedCornerShape(14.dp),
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

@Composable
fun InventoryScreen(
  profile: PlayerProfileEntity,
  ownedItems: List<OwnedItemEntity>,
  onToggleEquip: (ItemId) -> Unit,
  onUpgradeSlot: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  val ownedMap = ownedItems.associateBy { it.itemId }
  val equipped = ownedItems.filter { it.equippedOrder >= 0 }.sortedBy { it.equippedOrder }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Inventory & Kombo", bankBalance = profile.bankBalance, onBack = onBack)

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Slot Aktif (${equipped.size}/${profile.maxInventorySlots})",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (profile.maxInventorySlots < 4) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = onUpgradeSlot,
                  colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
                  modifier = Modifier.testTag("upgrade_slot_button"),
                ) {
                  Text("+1 Slot (Rp450rb)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              repeat(profile.maxInventorySlots) { idx ->
                val slotItem = equipped.getOrNull(idx)?.let { runCatching { ItemId.valueOf(it.itemId) }.getOrNull() }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = if (slotItem != null) Color(slotItem.iconHex).copy(alpha = 0.25f) else ArcadeNavyDeep,
                  border = androidx.compose.foundation.BorderStroke(1.dp, if (slotItem != null) Color(slotItem.iconHex) else ArcadeNavyBorder),
                  modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clickable(enabled = slotItem != null) { slotItem?.let(onToggleEquip) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                    if (slotItem != null) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ModernItemIcon(item = slotItem, modifier = Modifier.size(32.dp))
                        Text(
                          slotItem.shortTag,
                          style = MaterialTheme.typography.labelSmall,
                          color = TextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    } else {
                      Text(
                        "KOSONG",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        Text("Kombinasi Item Rahasia", style = MaterialTheme.typography.titleLarge, color = GoldBright, modifier = Modifier.padding(top = 6.dp))
      }
      items(ItemCombo.entries) { combo ->
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(combo.title, style = MaterialTheme.typography.titleMedium, color = GoldBright)
            Text(combo.recipeLabel, style = MaterialTheme.typography.labelLarge, color = CyanAccent)
            Text(combo.effectSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
      }

      item {
        Text("Item Dimiliki", style = MaterialTheme.typography.titleLarge, color = TextPrimary, modifier = Modifier.padding(top = 6.dp))
      }
      val ownedEntries = ItemId.entries.filter { (ownedMap[it.name]?.count ?: 0) > 0 }
      if (ownedEntries.isEmpty()) {
        item {
          Text("Belum ada item — mampir ke Toko dulu!", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        }
      }
      items(ownedEntries) { item ->
        val row = ownedMap[item.name]!!
        val isEquipped = row.equippedOrder >= 0
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(item.iconHex).copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              ModernItemIcon(item = item, modifier = Modifier.size(34.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("${item.title} (x${row.count})", style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onToggleEquip(item) },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isEquipped) Color(0xFFEF4444) else EmeraldPrimary,
                contentColor = if (isEquipped) TextPrimary else TextDark,
              ),
              modifier = Modifier.testTag("equip_${item.name.lowercase()}"),
            ) {
              Text(if (isEquipped) "LEPAS" else "PASANG", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
fun CollectionScreen(
  profile: PlayerProfileEntity,
  unlockedKeys: Set<String>,
  onSelectSkin: (String) -> Unit,
  onSelectPet: (String) -> Unit,
  onBuyRevengeCosmetic: (kind: String, id: String, price: Long, isFree: Boolean, label: String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Koleksi Ular & Pet", bankBalance = profile.bankBalance, onBack = onBack)

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item { Text("Crazy Snake Skins", style = MaterialTheme.typography.titleLarge, color = EmeraldBright) }
      items(GameCatalog.skins) { skin ->
        val unlocked = skin.isFree || "SKIN:${skin.id}" in unlockedKeys
        val active = profile.activeSkinId == skin.id
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(
            if (active) 2.dp else 1.dp,
            if (active) EmeraldBright else ArcadeNavyBorder,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ModernCosmeticSwatch(
              primaryColor = Color(skin.headHex),
              secondaryColor = Color(skin.stripeHex),
              size = 48.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(skin.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(skin.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Button(
              onClick = { onSelectSkin(skin.id) },
              colors = ButtonDefaults.buttonColors(
                containerColor = when {
                  active -> EmeraldPrimary
                  unlocked -> CyanAccent
                  else -> GoldSecondary
                },
                contentColor = TextDark,
              ),
              modifier = Modifier.testTag("skin_${skin.id}"),
            ) {
              Text(
                when {
                  active -> "DIPAKAI"
                  unlocked -> "PAKAI"
                  else -> formatRupiah(skin.price)
                },
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }

      item { Text("Pet Companions", style = MaterialTheme.typography.titleLarge, color = CyanAccent, modifier = Modifier.padding(top = 6.dp)) }
      items(GameCatalog.pets) { pet ->
        val unlocked = pet.isFree || "PET:${pet.id}" in unlockedKeys
        val active = profile.activePetId == pet.id
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(
            if (active) 2.dp else 1.dp,
            if (active) CyanAccent else ArcadeNavyBorder,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ModernCosmeticSwatch(
              primaryColor = Color(pet.bodyHex),
              secondaryColor = Color(pet.earHex),
              size = 46.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(pet.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(pet.perkLabel, style = MaterialTheme.typography.bodyMedium, color = GoldBright)
            }
            Button(
              onClick = { onSelectPet(pet.id) },
              colors = ButtonDefaults.buttonColors(
                containerColor = when {
                  active -> EmeraldPrimary
                  unlocked -> CyanAccent
                  else -> GoldSecondary
                },
                contentColor = TextDark,
              ),
            ) {
              Text(
                when {
                  active -> "AKTIF"
                  unlocked -> "PILIH"
                  else -> formatRupiah(pet.price)
                },
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }

      item { Text("Boss Collection", style = MaterialTheme.typography.titleLarge, color = GoldBright, modifier = Modifier.padding(top = 6.dp)) }
      items(GameCatalog.bosses) { boss ->
        val defeated = "BOSS:${boss.id}" in unlockedKeys
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(boss.name, style = MaterialTheme.typography.titleMedium, color = Color(boss.headHex), maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${boss.title} • Bounty ${formatRupiah(boss.bounty)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = if (defeated) Icons.Filled.CheckCircle else Icons.Filled.Lock,
              contentDescription = if (defeated) "Terkalahkan" else "Terkunci",
              tint = if (defeated) EmeraldBright else TextSecondary,
            )
          }
        }
      }

      item { Text("Revenge Arena • Sarung Tinju", style = MaterialTheme.typography.titleLarge, color = Color(0xFFFB7185), modifier = Modifier.padding(top = 6.dp)) }
      items(com.example.game.revenge.RevengeCatalog.gloves) { glove ->
        val unlocked = glove.isFree || "GLOVE:${glove.id}" in unlockedKeys
        val active = profile.activeGloveId == glove.id
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              ModernCosmeticSwatch(
                primaryColor = Color(glove.colorHex),
                secondaryColor = Color(glove.trimHex),
                size = 38.dp,
                isGlove = true,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(glove.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onBuyRevengeCosmetic("GLOVE", glove.id, glove.price, glove.isFree, glove.name) },
              colors = ButtonDefaults.buttonColors(containerColor = if (active) EmeraldPrimary else if (unlocked) CyanAccent else GoldSecondary, contentColor = TextDark),
            ) { Text(if (active) "DIPAKAI" else if (unlocked) "PAKAI" else formatRupiah(glove.price), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
          }
        }
      }

      item { Text("Kostum Hantu & Efek Pukulan", style = MaterialTheme.typography.titleLarge, color = CyanAccent, modifier = Modifier.padding(top = 6.dp)) }
      items(com.example.game.revenge.RevengeCatalog.costumes) { costume ->
        val unlocked = costume.isFree || "COSTUME:${costume.id}" in unlockedKeys
        val active = profile.activeGhostCostumeId == costume.id
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(costume.name, style = MaterialTheme.typography.titleMedium, color = Color(costume.tintHex), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onBuyRevengeCosmetic("COSTUME", costume.id, costume.price, costume.isFree, costume.name) },
              colors = ButtonDefaults.buttonColors(containerColor = if (active) EmeraldPrimary else if (unlocked) CyanAccent else GoldSecondary, contentColor = TextDark),
            ) { Text(if (active) "DIPAKAI" else if (unlocked) "PAKAI" else formatRupiah(costume.price), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
          }
        }
      }
      items(com.example.game.revenge.RevengeCatalog.hitEffects) { fx ->
        val unlocked = fx.isFree || "HITFX:${fx.id}" in unlockedKeys
        val active = profile.activeHitEffectId == fx.id
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(fx.name, style = MaterialTheme.typography.titleMedium, color = Color(fx.sparkHex), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onBuyRevengeCosmetic("HITFX", fx.id, fx.price, fx.isFree, fx.name) },
              colors = ButtonDefaults.buttonColors(containerColor = if (active) EmeraldPrimary else if (unlocked) CyanAccent else GoldSecondary, contentColor = TextDark),
            ) { Text(if (active) "DIPAKAI" else if (unlocked) "PAKAI" else formatRupiah(fx.price), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
          }
        }
      }
      items(com.example.game.revenge.RevengeCatalog.victoryPoses) { pose ->
        val unlocked = pose.isFree || "POSE:${pose.id}" in unlockedKeys
        val active = profile.activeVictoryPoseId == pose.id
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Pose: ${pose.name} (${pose.label})", style = MaterialTheme.typography.titleMedium, color = GoldBright, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { onBuyRevengeCosmetic("POSE", pose.id, pose.price, pose.isFree, pose.name) },
              colors = ButtonDefaults.buttonColors(containerColor = if (active) EmeraldPrimary else if (unlocked) CyanAccent else GoldSecondary, contentColor = TextDark),
            ) { Text(if (active) "DIPAKAI" else if (unlocked) "PAKAI" else formatRupiah(pose.price), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
          }
        }
      }
    }
  }
}

@Composable
fun AchievementsScreen(
  profile: PlayerProfileEntity,
  unlockedKeys: Set<String>,
  dailyProgress: Map<String, DailyProgressEntity>,
  onClaimDaily: (String, Long) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  val challenges = remember { GameCatalog.dailyChallengesFor(GameRepository.todaySeed()) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Achievement & Misi", bankBalance = profile.bankBalance, onBack = onBack)

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item { Text("Daily Challenge (Offline)", style = MaterialTheme.typography.titleLarge, color = CyanAccent) }
      items(challenges) { ch ->
        val row = dailyProgress[ch.id]
        val prog = (row?.progress ?: 0).coerceAtMost(ch.target)
        val claimed = row?.claimed ?: false
        val ready = prog >= ch.target && !claimed
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(ch.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(ch.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              }
              Button(
                onClick = { onClaimDaily(ch.id, ch.rewardBank) },
                enabled = ready,
                colors = ButtonDefaults.buttonColors(containerColor = GoldSecondary, contentColor = TextDark),
              ) {
                Text(if (claimed) "SELESAI" else formatRupiah(ch.rewardBank), style = MaterialTheme.typography.labelSmall)
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { (prog.toFloat() / ch.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
              color = EmeraldBright,
              trackColor = ArcadeNavyDeep,
            )
            Text("$prog / ${ch.target}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
          }
        }
      }

      item { Text("Pencapaian", style = MaterialTheme.typography.titleLarge, color = GoldBright, modifier = Modifier.padding(top = 6.dp)) }
      items(GameCatalog.achievements) { ach ->
        val done = "ACH:${ach.id}" in unlockedKeys
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
          border = androidx.compose.foundation.BorderStroke(1.dp, if (done) EmeraldBright else ArcadeNavyBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(ach.title, style = MaterialTheme.typography.titleMedium, color = if (done) EmeraldBright else TextPrimary)
              Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Text(
              if (done) "TERCAPAI" else "+${formatRupiah(ach.rewardBank)}",
              style = MaterialTheme.typography.labelLarge,
              color = if (done) EmeraldBright else GoldBright,
            )
          }
        }
      }
    }
  }
}

@Composable
fun StatsScreen(
  profile: PlayerProfileEntity,
  rivals: List<RivalRecordEntity>,
  history: List<MatchHistoryEntity>,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Statistik & Rival", bankBalance = profile.bankBalance, onBack = onBack)

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Profil: ${profile.name}", style = MaterialTheme.typography.titleLarge, color = EmeraldBright)
            Text("Total Pertandingan: ${profile.totalMatches}", color = TextPrimary)
            Text("Total KO Rival: ${profile.totalKills}  •  Boss: ${profile.bossesDefeated}", color = TextPrimary)
            Text("Total Lembaran Rupiah: ${profile.totalBills}", color = TextPrimary)
            Text("Kombo Rahasia Dipicu: ${profile.totalCombos}", color = CyanAccent)
            Text("Rekor Panjang Terbaik: ${profile.bestLength} segmen", color = GoldBright)
            Text("Rekor Wallet Terbaik: ${formatRupiah(profile.bestWallet)}", color = GoldBright)
            Text("Total Tersimpan di Bank: ${formatRupiah(profile.totalBanked)}", color = EmeraldBright)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "Revenge Duel: Menang ${profile.duelWins} • Kalah ${profile.duelLosses} • Seri ${profile.duelDraws} • Kabur ${profile.duelFlees} • Double KO ${profile.doubleKoCount}",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFFFB7185),
            )
          }
        }
      }

      item { Text("Rival Permanen (Memori AI)", style = MaterialTheme.typography.titleLarge, color = Color(0xFFFB7185)) }
      if (rivals.isEmpty()) {
        item { Text("Belum ada catatan rival — mainkan pertandingan untuk mulai membuat rivalitas!", color = TextSecondary) }
      }
      items(rivals.take(10)) { rv ->
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(rv.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("Kepribadian: ${rv.personality} • Dendam: Lv.${rv.grudgeLevel}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("W:${rv.lossesToPlayer} / L:${rv.winsAgainstPlayer}", style = MaterialTheme.typography.labelLarge, color = GoldBright)
          }
        }
      }

      item { Text("Leaderboard & Ringkasan Replay", style = MaterialTheme.typography.titleLarge, color = CyanAccent) }
      if (history.isEmpty()) {
        item { Text("Riwayat pertandingan masih kosong.", color = TextSecondary) }
      }
      items(history) { m ->
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("#${m.finalRank}/${m.totalParticipants} • ${m.modeName}", style = MaterialTheme.typography.titleMedium, color = GoldBright)
              Text("+${formatRupiah(m.bankDeposited)}", style = MaterialTheme.typography.labelLarge, color = EmeraldBright)
            }
            Text("Panjang ${m.maxLength} • KO ${m.kills} • ${m.billsEaten} lembar • ${m.durationSec}d", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("Replay: ${m.replaySummary}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  profile: PlayerProfileEntity,
  onSave: (String?, GraphicsQuality?, ControlScheme?, Boolean?) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }
  val quality = runCatching { GraphicsQuality.valueOf(profile.graphicsQuality) }.getOrDefault(GraphicsQuality.MEDIUM)
  val control = runCatching { ControlScheme.valueOf(profile.controlScheme) }.getOrDefault(ControlScheme.VIRTUAL_JOYSTICK)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ArcadeNavyDeep)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp),
  ) {
    ScreenTopBar(title = "Pengaturan", onBack = onBack)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Nama Pemain", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          OutlinedTextField(
            value = nameDraft,
            onValueChange = { if (it.length <= 18) nameDraft = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("settings_name_input"),
          )
          Button(
            onClick = { onSave(nameDraft.trim(), null, null, null) },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
          ) {
            Text("SIMPAN NAMA")
          }
        }
      }

      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Kualitas Grafik", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GraphicsQuality.entries.forEach { q ->
              FilterChip(
                selected = q == quality,
                onClick = { onSave(null, q, null, null) },
                label = { Text(q.label, maxLines = 1) },
              )
            }
          }
        }
      }

      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Kontrol Ular", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ControlScheme.entries.forEach { c ->
              FilterChip(
                selected = c == control,
                onClick = { onSave(null, null, c, null) },
                label = { Text(c.label, maxLines = 1) },
              )
            }
          }
        }
      }

      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Efek Suara Kartun", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text("Audio sintetis offline ringan", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(12.dp))
          Switch(
            checked = profile.soundEnabled,
            onCheckedChange = { onSave(null, null, null, it) },
          )
        }
      }
    }
  }
}
