package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("درباره من", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 20.dp,
                        bottom = innerPadding.calculateBottomPadding() + 24.dp,
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "نشان سازنده",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(60.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "مهندس محمد ویسی",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "سازنده برنامه یادآور دارو",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "نسخه ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            AboutSection(title = "معرفی برنامه") {
                Text(
                    "«یادآور دارو» اپلیکیشنی برای ثبت و مدیریت یادآوری‌های شخصی مرتبط با داروها و پیگیری زمان‌های تعیین‌شده است. هدف از طراحی این برنامه، کمک به نظم‌بخشیدن به اطلاعات و یادآوری‌های روزمره، دسترسی آسان به اطلاعات ثبت‌شده و کاهش فراموش‌شدن یادآوری‌هاست. این برنامه با رابط کاربری فارسی و تقویم شمسی طراحی شده و تلاش می‌کند تجربه‌ای ساده، قابل‌فهم و کاربردی در اختیار کاربران قرار دهد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AboutSection(title = "امکانات برنامه") {
                AboutBullet("ثبت و مدیریت اطلاعات داروها")
                AboutBullet("تنظیم یادآوری‌ها و اعلان‌ها")
                AboutBullet("نمایش و مدیریت زمان‌بندی یادآوری‌ها")
                AboutBullet("استفاده از تقویم شمسی")
                AboutBullet("ذخیره اطلاعات به‌صورت محلی روی دستگاه")
                AboutBullet("پشتیبان‌گیری و بازیابی اطلاعات")
                AboutBullet("رابط کاربری فارسی و ساده")
            }

            AboutSection(title = "درباره سازنده") {
                Text(
                    "مهندس محمد ویسی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "تحصیلات",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                AboutBullet("کارشناسی ارشد مهندسی الکترونیک")
                AboutBullet("کارشناسی مهندسی نرم‌افزار")
                Spacer(Modifier.height(12.dp))
                Text(
                    "در طراحی و توسعه نرم‌افزارها، تمرکز بر کاربردپذیری، سادگی رابط کاربری، حفظ حریم خصوصی کاربران، پایداری عملکرد و استفاده از فناوری‌های قابل‌اعتماد است. این برنامه نیز با همین رویکرد طراحی و توسعه داده شده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AboutSection(title = "توضیحات مهم") {
                Text(
                    "این برنامه صرفاً ابزاری برای ثبت اطلاعات و یادآوری‌های شخصی است و جایگزین تشخیص، تجویز یا راهنمایی پزشک و داروساز نیست. درباره نوع دارو، مقدار مصرف و زمان‌بندی درمان، همواره از دستور پزشک یا داروساز پیروی کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AboutSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun AboutBullet(text: String) {
    Text(
        text = "•  $text",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
