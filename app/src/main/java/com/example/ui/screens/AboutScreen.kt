package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("درباره برنامه", fontWeight = FontWeight.Bold) },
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
                        start = 22.dp,
                        end = 22.dp,
                        top = innerPadding.calculateTopPadding() + 18.dp,
                        bottom = innerPadding.calculateBottomPadding() + 28.dp,
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        modifier = Modifier.height(68.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "معرفی سازنده",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(17.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "مهندس محمد ویسی",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Justify,
                        )
                        Text(
                            "کارشناسی ارشد مهندسی الکترونیک",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            "کارشناسی مهندسی نرم‌افزار",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("یادآور دارو")
                Text(
                    "«یادآور دارو» برای ثبت و مدیریت یادآوری‌های شخصی و پیگیری زمان‌های تعیین‌شده طراحی شده است. این برنامه کمک می‌کند اطلاعات موردنیاز را در یک محیط منظم نگهداری کنید و یادآوری‌های روزمره را ساده‌تر مدیریت کنید. رابط کاربری فارسی و تقویم شمسی نیز برای دسترسی آسان‌تر و تجربه‌ای روان‌تر در نظر گرفته شده‌اند.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Justify,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("امکانات برنامه")
                FeatureLine("ثبت و مدیریت اطلاعات داروها")
                FeatureLine("تنظیم یادآوری‌ها و اعلان‌ها")
                FeatureLine("مشاهده و مدیریت زمان‌بندی یادآوری‌ها")
                FeatureLine("پشتیبانی از تقویم شمسی")
                FeatureLine("ذخیره اطلاعات به‌صورت محلی روی دستگاه")
                FeatureLine("پشتیبان‌گیری و بازیابی اطلاعات")
                FeatureLine("رابط کاربری فارسی و ساده")
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("رویکرد طراحی")
                Text(
                    "در توسعه این برنامه تلاش شده است سادگی استفاده، خوانایی اطلاعات، حفظ حریم خصوصی و پایداری عملکرد در اولویت باشد. اطلاعات ثبت‌شده به‌صورت محلی روی دستگاه نگهداری می‌شوند تا کاربر برای استفاده از امکانات اصلی برنامه به اتصال دائمی اینترنت وابسته نباشد.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("توضیحات مهم")
                Text(
                    "این برنامه ابزاری برای ثبت اطلاعات و یادآوری‌های شخصی است و جایگزین تشخیص، تجویز یا راهنمایی پزشک و داروساز نیست. درباره نوع دارو، مقدار مصرف و زمان‌بندی درمان، همواره مطابق دستور پزشک یا داروساز عمل کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "نسخه ${BuildConfig.VERSION_NAME}",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Justify,
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Justify,
    )
}

@Composable
private fun FeatureLine(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "✓",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Justify,
        )
    }
}
