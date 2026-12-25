package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "درباره برنامه",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
            )
        },
        containerColor = colors.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = innerPadding.calculateTopPadding() + 14.dp,
                        bottom = innerPadding.calculateBottomPadding() + 30.dp,
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DeveloperHero()

            SectionCard(
                title = "یادآور دارو",
                icon = Icons.Rounded.Medication,
                accent = colors.primary,
            ) {
                BodyText(
                    "«یادآور دارو» برای کمک به ثبت و مدیریت یادآوری‌های شخصی طراحی شده است. با استفاده از این برنامه می‌توانید اطلاعات داروهای خود را در محیطی منظم نگهداری کنید، زمان‌های یادآوری را مدیریت کنید و سوابق ثبت‌شده را در دسترس داشته باشید. طراحی فارسی و پشتیبانی از تقویم شمسی، استفاده روزمره از برنامه را ساده‌تر می‌کند."
                )
            }

            SectionCard(
                title = "امکانات برنامه",
                icon = Icons.Rounded.CheckCircle,
                accent = colors.secondary,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    FeatureRow(
                        icon = Icons.Rounded.Medication,
                        title = "مدیریت اطلاعات داروها",
                        description = "ثبت و نگهداری اطلاعات داروها در یک محیط یکپارچه.",
                        accent = colors.primary,
                    )
                    FeatureRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "یادآوری و اعلان‌ها",
                        description = "تنظیم و مدیریت یادآوری‌ها برای زمان‌های موردنظر.",
                        accent = colors.tertiary,
                    )
                    FeatureRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "تقویم شمسی",
                        description = "نمایش و انتخاب تاریخ‌ها با تقویم فارسی.",
                        accent = colors.secondary,
                    )
                    FeatureRow(
                        icon = Icons.Rounded.History,
                        title = "سوابق",
                        description = "دسترسی به سوابق ثبت‌شده برای مرور وضعیت یادآوری‌ها.",
                        accent = colors.primary,
                    )
                    FeatureRow(
                        icon = Icons.Rounded.Backup,
                        title = "پشتیبان‌گیری",
                        description = "امکان نگهداری نسخه پشتیبان و بازیابی اطلاعات.",
                        accent = colors.secondary,
                    )
                }
            }

            SectionCard(
                title = "سادگی و حریم خصوصی",
                icon = Icons.Rounded.CloudOff,
                accent = colors.primary,
            ) {
                BodyText(
                    "برنامه با تمرکز بر سادگی، خوانایی و استفاده آفلاین طراحی شده است. اطلاعات اصلی برنامه به‌صورت محلی روی دستگاه نگهداری می‌شوند و برای استفاده از امکانات اصلی، اتصال دائمی اینترنت لازم نیست."
                )
                InfoStrip(
                    icon = Icons.Rounded.Security,
                    text = "اطلاعات ثبت‌شده برای استفاده شخصی شما در برنامه نگهداری می‌شوند.",
                    accent = colors.primary,
                )
            }

            SectionCard(
                title = "نکته مهم",
                icon = Icons.Rounded.Info,
                accent = colors.tertiary,
            ) {
                BodyText(
                    "این برنامه ابزاری برای ثبت اطلاعات و یادآوری‌های شخصی است و جایگزین تشخیص، تجویز یا راهنمایی پزشک و داروساز نیست. درباره نوع دارو، مقدار مصرف و زمان‌بندی درمان، همواره مطابق دستور پزشک یا داروساز عمل کنید."
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "یادآور دارو",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "نسخه ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DeveloperHero() {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = colors.primary.copy(alpha = 0.12f),
                spotColor = colors.primary.copy(alpha = 0.16f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.primary,
                        colors.secondary,
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = shape,
            )
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.size(82.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f),
            border = androidx.compose.foundation.BorderStroke(
                width = 1.5.dp,
                color = Color.White.copy(alpha = 0.55f),
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "معرفی سازنده",
                    tint = Color.White,
                    modifier = Modifier.size(42.dp),
                )
            }
        }

        Text(
            text = "مهندس محمد ویسی",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )

        Text(
            text = "طراح و توسعه‌دهنده برنامه",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DegreeChip("کارشناسی ارشد مهندسی الکترونیک")
            DegreeChip("کارشناسی مهندسی نرم‌افزار")
        }
    }
}

@Composable
private fun DegreeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.13f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = Color.White.copy(alpha = 0.32f),
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 25.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Start,
                )
            }
            content()
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Justify,
        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.18f,
    )
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    accent: Color,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(
                    width = 1.dp,
                    color = accent.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(13.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                textAlign = TextAlign.Start,
            )
            Text(
                text = description,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Justify,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15f,
            )
        }
    }
}

@Composable
private fun InfoStrip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(accent.copy(alpha = 0.09f))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.20f),
                shape = RoundedCornerShape(15.dp),
            )
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Justify,
        )
    }
}
