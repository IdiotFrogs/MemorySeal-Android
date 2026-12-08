package com.idiotfrogs.home.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.idiotfrogs.designsystem.component.MSText
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.designsystem.util.wavyStroke
import com.idiotfrogs.resource.R
import com.skydoves.landscapist.glide.GlideImage
// 0단계, 1단계 보정 값
private const val INDEX_ADJUST_VALUE = 2
/** 사진 영역에 준 offset. 가이드 이미지도 동일하게 올려 바디 하단선에 맞춘다. */
private val BODY_OFFSET_Y = (-10).dp

enum class DefaultGuideItem(val imgRes: Int, val bigHeight: Dp, val midHeight: Dp) {
    STEP_2(imgRes = R.drawable.img_ticket_guide_step2, bigHeight = 328.dp, midHeight = 302.dp),
    STEP_3(imgRes = R.drawable.img_ticket_guide_step3, bigHeight = 328.dp, midHeight = 302.dp),
    STEP_4(imgRes = R.drawable.img_ticket_guide_step4, bigHeight = 328.dp, midHeight = 302.dp),
    STEP_5(imgRes = R.drawable.img_ticket_guide_step5, bigHeight = 442.dp, midHeight = 390.dp)
}

enum class SmallGuideItem(val imgRes: Int, val height: Dp) {
    STEP_2(imgRes = R.drawable.img_ticket_guide_step2_small, height = 148.dp),
    STEP_3(imgRes = R.drawable.img_ticket_guide_step3_small, height = 156.dp),
    STEP_4(imgRes = R.drawable.img_ticket_guide_step4_small, height = 183.dp),
    STEP_5(imgRes = R.drawable.img_ticket_guide_step5_small, height = 214.dp)
}

@Composable
fun HomeBigTicket(
    modifier: Modifier = Modifier,
    title: String,
    openedAt: String,
    imageUrl: String?,
    step: Int,
) {
    // 티켓 바디(헤더 + 사진). 가이드 이미지는 이 Box 하단을 기준으로 정렬된다.
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 21.dp)
        ) {
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .wavyStroke(
                        color = MSTheme.color.greyG5,
                        fillColor = MSTheme.color.primaryNormal,
                        strokeWidth = 4.dp,
                        amplitude = 1.dp,
                        spacing = 4.dp,
                    )
                    .fillMaxWidth()
                    .height(94.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MSText(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.dp,
                        color = MSTheme.color.greyG5
                    )
                    MSText(
                        text = openedAt,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.dp,
                        color = MSTheme.color.greyG5.copy(alpha = 0.6f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset(y = BODY_OFFSET_Y)
                    .wavyStroke(
                        strokeWidth = 4.dp,
                        color = MSTheme.color.greyG5,
                        fillColor = MSTheme.color.white,
                        amplitude = (1.5).dp,
                        spacing = 4.dp,
                    )
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                val mask = ImageBitmap.imageResource(id = R.drawable.img_mask_main)
                GlideImage(
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .fillMaxSize()
                        .padding(24.dp)
                        .drawWithCache {
                            onDrawWithContent {
                                drawContent()
                                drawImage(
                                    image = mask,
                                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        },
                    imageModel = { imageUrl ?: R.drawable.img_sample },
                    previewPlaceholder = painterResource(R.drawable.img_sample),
                )
            }
        }
        DefaultGuideItem.entries.getOrNull(step - INDEX_ADJUST_VALUE)?.let {
            Image(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = BODY_OFFSET_Y)
                    .fillMaxWidth()
                    .height(it.bigHeight),
                painter = painterResource(it.imgRes),
                contentDescription = "img_ticket_guide"
            )
        }
    }
}

@Composable
fun HomeMiddleTicket(
    modifier: Modifier = Modifier,
    title: String,
    openedAt: String,
    imageUrl: String?,
    step: Int
) {
    // 티켓 바디(헤더 + 사진). 가이드 이미지는 이 Box 하단을 기준으로 정렬된다.
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 바깥 27/31dp는 Pager의 contentPadding으로 올라갔다(HomeOpenedBanner 참고).
                // 51-27 / 53-31 이라 바디가 그려지는 위치·크기는 이전과 동일하다.
                .padding(start = 24.dp, end = 22.dp)
        ) {
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .wavyStroke(
                        color = MSTheme.color.greyG5,
                        fillColor = MSTheme.color.primaryNormal,
                        strokeWidth = 4.dp,
                        amplitude = 1.dp,
                        spacing = 4.dp,
                    )
                    .fillMaxWidth()
                    .height(89.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MSText(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.dp,
                        color = MSTheme.color.greyG5
                    )
                    MSText(
                        text = openedAt,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.dp,
                        color = MSTheme.color.greyG5.copy(alpha = 0.6f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset(y = BODY_OFFSET_Y)
                    .wavyStroke(
                        strokeWidth = 4.dp,
                        color = MSTheme.color.greyG5,
                        fillColor = MSTheme.color.white,
                        amplitude = (1.5).dp,
                        spacing = 4.dp,
                    )
                    .fillMaxWidth()
                    .height(278.dp)
            ) {
                val mask = ImageBitmap.imageResource(id = R.drawable.img_mask_main)
                GlideImage(
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .fillMaxSize()
                        .padding(24.dp)
                        .drawWithCache {
                            onDrawWithContent {
                                drawContent()
                                drawImage(
                                    image = mask,
                                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        },
                    imageModel = { imageUrl ?: R.drawable.img_sample },
                    previewPlaceholder = painterResource(R.drawable.img_sample),
                )
            }
        }
        DefaultGuideItem.entries.getOrNull(step - INDEX_ADJUST_VALUE)?.let {
            Image(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = BODY_OFFSET_Y)
                    // 기존 padding(27/31)은 Pager의 contentPadding으로 옮겼다.
                    .fillMaxWidth()
                    .height(it.midHeight),
                painter = painterResource(it.imgRes),
                contentDescription = "img_ticket_guide"
            )
        }
    }
}

@Composable
fun HomeSmallTicket(
    modifier: Modifier = Modifier,
    dDayCount: String?,
    createdAt: String,
    title: String,
    imageUrl: String?,
    step: Int,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // 티켓 바디(헤더 + 사진). 가이드 이미지는 이 Box 하단을 기준으로 정렬된다.
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .zIndex(1f)
                        .wavyStroke(
                            color = MSTheme.color.greyG5,
                            fillColor = MSTheme.color.primaryNormal,
                            amplitude = 1.dp,
                            spacing = 4.dp,
                        )
                        .fillMaxWidth()
                        .height(55.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (dDayCount != null) {
                        Row(
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .background(
                                    color = MSTheme.color.primaryLight.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                modifier = Modifier.size(16.dp),
                                painter = painterResource(R.drawable.ic_shovels),
                                contentDescription = "ic_shovels"
                            )
                            MSText(
                                text = dDayCount,
                                fontSize = 12.dp,
                                fontWeight = FontWeight.SemiBold,
                                color = MSTheme.color.greyG5
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .offset(y = BODY_OFFSET_Y)
                        .wavyStroke(
                            color = MSTheme.color.greyG5,
                            fillColor = MSTheme.color.white,
                            amplitude = (1.5).dp,
                            spacing = 4.dp,
                        )
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) {
                    val mask = ImageBitmap.imageResource(id = R.drawable.img_mask_main)
                    GlideImage(
                        modifier = Modifier
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .fillMaxSize()
                            .padding(12.dp)
                            .drawWithCache {
                                onDrawWithContent {
                                    drawContent()
                                    drawImage(
                                        image = mask,
                                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            },
                        imageModel = { imageUrl ?: R.drawable.img_sample },
                        previewPlaceholder = painterResource(R.drawable.img_sample),
                    )
                }
            }
            SmallGuideItem.entries.getOrNull(step - INDEX_ADJUST_VALUE)?.let {
                Image(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = BODY_OFFSET_Y)
                        .fillMaxWidth()
                        .height(it.height),
                    painter = painterResource(it.imgRes),
                    contentDescription = "img_ticket_guide"
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(start = 14.dp, end = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp)) // 위에서 offset 준 만큼 원본에서 차감
            MSText(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.dp,
                color = MSTheme.color.greyG5
            )
            Spacer(modifier = Modifier.height(8.dp))
            MSText(
                text = createdAt,
                fontWeight = FontWeight.Normal,
                fontSize = 12.dp,
                color = MSTheme.color.greyG5.copy(alpha = 0.6f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeSmallTicketPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        HomeSmallTicket(
            dDayCount = "D-15",
            createdAt = "2027. 10. 24.",
            title = "제주에서 보낸 여름",
            imageUrl = null,
            step = 1
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeBigTicketPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        HomeBigTicket(
            title = "제주에서 보낸 여름",
            openedAt = "2027. 08. 20.",
            imageUrl = null,
            step = 3,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeMiddleTicketPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        HomeMiddleTicket(
            title = "제주에서 보낸 여름",
            openedAt = "2027. 08. 20.",
            imageUrl = null,
            step = 2,
        )
    }
}