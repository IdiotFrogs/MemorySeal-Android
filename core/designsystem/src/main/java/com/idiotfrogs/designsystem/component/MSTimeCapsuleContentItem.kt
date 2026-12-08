package com.idiotfrogs.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.resource.R
import com.skydoves.landscapist.glide.GlideImage

@Composable
fun MSTimeCapsuleContentItem(
    uiModel: MSTimeCapsuleContentUiModel,
    isMine: Boolean,
    authorNickname: String = "",
    authorProfileImageUrl: String = "",
    showAuthor: Boolean = false,
    modifier: Modifier = Modifier,
    onImageClick: ((Int) -> Unit)? = null,
) {
    val message = uiModel.message
    val imageUrls = uiModel.imageUrls

    if (isMine) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            message?.let { text ->
                MSText(
                    modifier = Modifier
                        .widthIn(max = 284.dp)
                        .background(
                            color = MSTheme.color.primaryLight,
                            shape = RoundedCornerShape(20.dp),
                        )
                        .padding(16.dp),
                    text = text,
                    fontSize = 16.dp,
                    fontWeight = FontWeight.Normal,
                    color = MSTheme.color.greyG5,
                )
            }

            if (imageUrls.isNotEmpty()) {
                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                }

                MSGalleryLayout(
                    images = imageUrls,
                    isSeal = false,
                    onImageClick = onImageClick,
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (showAuthor) {
                GlideImage(
                    modifier = Modifier
                        .padding(top = 22.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MSTheme.color.greyG1),
                    imageModel = { authorProfileImageUrl },
                    previewPlaceholder = painterResource(R.drawable.img_empty_profile),
                    loading = {
                        AuthorProfilePlaceholder()
                    },
                    failure = {
                        AuthorProfilePlaceholder()
                    },
                )
            } else {
                Spacer(Modifier.size(24.dp))
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.Start,
            ) {
                if (showAuthor) {
                    MSText(
                        text = authorNickname,
                        fontSize = 10.dp,
                        fontWeight = FontWeight.Medium,
                        color = MSTheme.color.greyG3,
                    )

                    Spacer(Modifier.height(8.dp))
                }

                message?.let { text ->
                    MSText(
                        modifier = Modifier
                            .widthIn(max = 284.dp)
                            .background(
                                color = MSTheme.color.bgNormal,
                                shape = RoundedCornerShape(20.dp),
                            )
                            .padding(16.dp),
                        text = text,
                        fontSize = 16.dp,
                        fontWeight = FontWeight.Normal,
                        color = MSTheme.color.greyG5,
                    )
                }

                if (imageUrls.isNotEmpty()) {
                    if (message != null) {
                        Spacer(Modifier.height(8.dp))
                    }

                    MSGalleryLayout(
                        images = imageUrls,
                        isSeal = false,
                        onImageClick = onImageClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorProfilePlaceholder() {
    Image(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape),
        painter = painterResource(R.drawable.img_empty_profile),
        contentDescription = null,
        contentScale = ContentScale.Crop,
    )
}

@Immutable
data class MSTimeCapsuleContentUiModel(
    val message: String?,
    val imageUrls: List<String>,
)

@Preview(showBackground = true)
@Composable
private fun MSTimeCapsuleContentItemPreview() {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        val photos = previewPhotoUris(LocalContext.current.packageName)
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MSTimeCapsuleContentItem(
                uiModel = MSTimeCapsuleContentUiModel(
                    message = "우리의 첫 여행을 기억해?",
                    imageUrls = photos.take(1),
                ),
                isMine = true,
            )
            MSTimeCapsuleContentItem(
                uiModel = MSTimeCapsuleContentUiModel(
                    message = "다음에 또 같이 가자.",
                    imageUrls = emptyList(),
                ),
                isMine = false,
                authorNickname = "메실",
                showAuthor = true,
            )
        }
    }
}