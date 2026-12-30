package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.game.model.BossDef
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.formatRupiah
import com.example.ui.components.ModernMenuIconBadge
import com.example.ui.theme.ArcadeNavyBorder
import com.example.ui.theme.ArcadeNavyCard
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.AppScreen

@Composable
fun MainMenuScreen(
  profile: PlayerProfileEntity,
  selectedMode: GameMode,
  onPlay: () -> Unit,
  onOpenModeSelect: () -> Unit,
  onNavigate: (AppScreen) -> Unit,
) {
  val scrollState = rememberScrollState()
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF0A2E4D), ArcadeNavyDeep),
        ),
      )
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

    if (isLandscape) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left column: Hero banner + juicy PLAY button + Mode strip
        Column(
          modifier = Modifier
            .weight(1.08f)
            .verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          HeroBannerCard()
          Spacer(modifier = Modifier.height(12.dp))
          PlayActionButton(selectedMode = selectedMode, onPlay = onPlay)
          Spacer(modifier = Modifier.height(8.dp))
          ModeStripCard(selectedMode = selectedMode, onOpenModeSelect = onOpenModeSelect)
        }

        // Right column: Bank & Profile header + 6 vibrant navigation tiles
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          BankProfileHeader(profile = profile, onNavigate = onNavigate)
          Spacer(modifier = Modifier.height(12.dp))
          MenuTileGrid(onNavigate = onNavigate)
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Mata uang virtual kartun — 100% offline & adil.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 600.dp)
          .align(Alignment.Center)
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        BankProfileHeader(profile = profile, onNavigate = onNavigate)
        Spacer(modifier = Modifier.height(14.dp))
        HeroBannerCard()
        Spacer(modifier = Modifier.height(16.dp))
        PlayActionButton(selectedMode = selectedMode, onPlay = onPlay)
        Spacer(modifier = Modifier.height(10.dp))
        ModeStripCard(selectedMode = selectedMode, onOpenModeSelect = onOpenModeSelect)
        Spacer(modifier = Modifier.height(16.dp))
        MenuTileGrid(onNavigate = onNavigate)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Mata uang virtual kartun untuk hiburan — bukan uang asli.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary.copy(alpha = 0.72f),
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun BankProfileHeader(
  profile: PlayerProfileEntity,
  onNavigate: (AppScreen) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = ArcadeNavyCard,
      border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldSecondary.copy(alpha = 0.7f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.AccountBalance,
          contentDescription = "Bank Balance",
          tint = GoldBright,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text("BANK AMAN", style = MaterialTheme.typography.labelSmall, color = GoldBright)
          Text(
            formatRupiah(profile.bankBalance),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(8.dp))
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = ArcadeNavyCard,
      border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeNavyBorder),
      modifier = Modifier
        .weight(1f, fill = false)
        .testTag("menu_profile_chip")
        .clickable { onNavigate(AppScreen.STATS) },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(EmeraldBright),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = profile.name,
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HeroBannerCard() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(26.dp))
      .border(2.dp, EmeraldBright.copy(alpha = 0.65f), RoundedCornerShape(26.dp)),
  ) {
    val previewPainter = if (LocalInspectionMode.current) {
      painterResource(R.drawable.img_hero_banner_1798644951915)
    } else null
    AsyncImage(
      model = R.drawable.img_hero_banner_1798644951915,
      contentDescription = "Gendev Rupiah Snake Key Art",
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.horizontalGradient(
            colors = listOf(Color(0xD905182B), Color(0x5505182B), Color.Transparent),
          ),
        ),
    )
    Column(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
      Surface(color = GoldSecondary, shape = RoundedCornerShape(10.dp)) {
        Text(
          text = "100% OFFLINE ARCADE",
          style = MaterialTheme.typography.labelSmall,
          color = TextDark,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "GENDEV\nRUPIAH SNAKE",
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp, lineHeight = 30.sp),
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Kumpulkan uang virtual • Duel Hantu!",
        style = MaterialTheme.typography.bodyMedium,
        color = EmeraldBright,
      )
    }
  }
}

@Composable
private fun PlayActionButton(selectedMode: GameMode, onPlay: () -> Unit) {
  Button(
    onClick = onPlay,
    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier
      .fillMaxWidth()
      .height(58.dp)
      .testTag("play_button"),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
  ) {
    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "PLAY • ${selectedMode.title.uppercase()}",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun ModeStripCard(selectedMode: GameMode, onOpenModeSelect: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = ArcadeNavyCard,
    border = androidx.compose.foundation.BorderStroke(1.dp, Color(selectedMode.badgeHex).copy(alpha = 0.7f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("mode_select_button")
      .clickable { onOpenModeSelect() },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          "MODE: ${selectedMode.title}",
          style = MaterialTheme.typography.titleMedium,
          color = Color(selectedMode.badgeHex),
        )
        Text(
          selectedMode.tagline,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          maxLines = 1,
        )
      }
      Surface(
        color = Color(selectedMode.badgeHex).copy(alpha = 0.2f),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(
          "GANTI",
          style = MaterialTheme.typography.labelLarge,
          color = Color(selectedMode.badgeHex),
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun MenuTileGrid(onNavigate: (AppScreen) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MenuTile("SHOP", "12 Item Kocak", Icons.Filled.ShoppingBag, CoralTertiary, "menu_shop", { onNavigate(AppScreen.SHOP) }, Modifier.weight(1f))
      MenuTile("INVENTORY", "Slot & Kombo", Icons.Filled.Backpack, CyanAccent, "menu_inventory", { onNavigate(AppScreen.INVENTORY) }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MenuTile("COLLECTION", "Skin • Tinju", Icons.Filled.Pets, VioletAccent, "menu_collection", { onNavigate(AppScreen.COLLECTION) }, Modifier.weight(1f))
      MenuTile("ACHIEVEMENTS", "Misi Harian", Icons.Filled.EmojiEvents, GoldSecondary, "menu_achievements", { onNavigate(AppScreen.ACHIEVEMENTS) }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MenuTile("STATISTICS", "Rival & Duel", Icons.Filled.BarChart, EmeraldBright, "menu_stats", { onNavigate(AppScreen.STATS) }, Modifier.weight(1f))
      MenuTile("SETTINGS", "Grafik & Kontrol", Icons.Filled.Settings, TextSecondary, "menu_settings", { onNavigate(AppScreen.SETTINGS) }, Modifier.weight(1f))
    }
  }
}

@Composable
private fun MenuTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .height(82.dp)
      .testTag(tag)
      .clickable { onClick() },
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArcadeNavyCard),
    border = androidx.compose.foundation.BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ModernMenuIconBadge(
        icon = icon,
        contentDescription = title,
        accent = accent,
        size = 46.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
fun ModeSelectScreen(
  selectedMode: GameMode,
  selectedTeam: Int,
  selectedBoss: BossDef,
  onSelectMode: (GameMode) -> Unit,
  onSelectTeam: (Int) -> Unit,
  onSelectBoss: (BossDef) -> Unit,
  onStartMode: (GameMode) -> Unit,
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
    ScreenTopBar(title = "Pilih Mode Arena", onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      items(GameMode.entries) { mode ->
        val isSelected = mode == selectedMode
        val accent = Color(mode.badgeHex)
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mode_card_${mode.name.lowercase()}")
            .clickable { onSelectMode(mode) },
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isSelected) accent.copy(alpha = 0.18f) else ArcadeNavyCard,
          ),
          border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.2.dp else 1.dp,
            color = if (isSelected) accent else ArcadeNavyBorder,
          ),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(mode.title, style = MaterialTheme.typography.titleLarge, color = accent)
                Spacer(modifier = Modifier.height(2.dp))
                Text(mode.tagline, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "${mode.botCount} AI • Bonus Bank ${mode.bankBonusMultiplier}x",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldBright,
                )
              }
              Button(
                onClick = { onStartMode(mode) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TextDark),
                shape = RoundedCornerShape(16.dp),
              ) {
                Text("MAIN", style = MaterialTheme.typography.labelLarge)
              }
            }

            // Team selection when Team Battle is expanded
            if (mode == GameMode.TEAM_BATTLE && isSelected) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = { onSelectTeam(1) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedTeam == 1) Color(0xFFEF4444) else ArcadeNavyDeep,
                    contentColor = TextPrimary,
                  ),
                  modifier = Modifier.weight(1f),
                ) { Text("TIM MERAH") }
                Button(
                  onClick = { onSelectTeam(2) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedTeam == 2) Color(0xFF0EA5E9) else ArcadeNavyDeep,
                    contentColor = TextPrimary,
                  ),
                  modifier = Modifier.weight(1f),
                ) { Text("TIM BIRU") }
              }
            }

            // Boss picker with generated boss illustration
            if (mode == GameMode.BOSS_BATTLE && isSelected) {
              Spacer(modifier = Modifier.height(12.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(16f / 9f)
                  .clip(RoundedCornerShape(16.dp)),
              ) {
                val previewPainter = if (LocalInspectionMode.current) {
                  painterResource(R.drawable.img_boss_emblem_1798644952739)
                } else null
                AsyncImage(
                  model = R.drawable.img_boss_emblem_1798644952739,
                  contentDescription = "Boss Dragon Snake",
                  placeholder = previewPainter,
                  error = previewPainter,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameCatalog.bosses.forEach { boss ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (boss.id == selectedBoss.id) GoldSecondary else ArcadeNavyDeep,
                    modifier = Modifier
                      .weight(1f)
                      .clickable { onSelectBoss(boss) },
                  ) {
                    Text(
                      boss.name,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (boss.id == selectedBoss.id) TextDark else TextPrimary,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ScreenTopBar(
  title: String,
  bankBalance: Long? = null,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("back_button"),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Kembali",
          tint = TextPrimary,
          modifier = Modifier.size(26.dp),
        )
      }
      Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (bankBalance != null) {
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavyCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.7f)),
      ) {
        Text(
          text = formatRupiah(bankBalance),
          style = MaterialTheme.typography.labelLarge,
          color = GoldBright,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}
