package com.idiotfrogs.home.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.wavyStroke
import com.idiotfrogs.resource.R
import com.skydoves.landscapist.glide.GlideImage

@Composable
fun HomeRemindBanner(
    modifier: Modifier = Modifier,
    title: String,
    content: String,
    mainImageUrl: String,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(213.dp)
            .wavyStroke(
                strokeWidth = 4.dp,
                cornerRadius = 27.dp,
                color = MSTheme.color.greyG5,
                fillColor = MSTheme.color.bgNormal,
                clipContent = true
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = 20.dp, end = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MSText(
                    text = content,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.dp,
                    color = MSTheme.color.greyG5
                )
                MSText(
                    text = title,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.dp,
                    color = MSTheme.color.greyG5
                )
            }
            Box(
                modifier = Modifier
                    .size(53.dp)
                    .wavyStroke(
                        color = MSTheme.color.black,
                        clipContent = true
                    )
            ) {
                GlideImage(
                    modifier = Modifier.fillMaxSize(),
                    imageModel = { mainImageUrl.takeIf { it.isNotEmpty() } ?: R.drawable.img_sample },
                )
            }
        }
        Image(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            painter = painterResource(R.drawable.img_remind_banner_bg),
            contentScale = ContentScale.FillBounds,
            contentDescription = "img_remind_banner_bg"
        )
    }
}

@Preview
@Composable
private fun HomeRemindBannerPreview() {
    HomeRemindBanner(
        title = "여름에 남긴 추억",
        content = "작년 여름에 남긴 티켓을 다시 열어보세요.",
        mainImageUrl = ""
    )
}