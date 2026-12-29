/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Compact 5-button transport row:
 * Like (24dp) · Previous (28dp) · Play/Pause circle (64dp / 32dp icon) · Next (28dp) · Add to playlist (24dp).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun CompactPlayerTransportControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onSkipPrevious: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    onSkipNext: (() -> Unit)?,
    onAddToPlaylist: (() -> Unit)?,
    iconTint: Color,
    playContainerColor: Color,
    playContentColor: Color,
    modifier: Modifier = Modifier,
    showLoadingIndicator: Boolean = true,
    onLongSkipPrevious: (() -> Unit)? = null,
    onLongSkipNext: (() -> Unit)? = null,
    likedTint: Color = MaterialTheme.colorScheme.error,
    playPauseFocusRequester: FocusRequester? = null,
) {
    val likeDesc = stringResource(Res.string.action_like)
    val previousDesc = stringResource(Res.string.previous)
    val nextDesc = stringResource(Res.string.next)
    val playPauseDesc = stringResource(if (isPlaying) Res.string.pause else Res.string.play)
    val addToPlaylistDesc = stringResource(Res.string.add_to_playlist)

    Row(
        modifier = modifier.fillMaxWidth().height(64.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleLike,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Outlined.FavoriteBorder,
                contentDescription = likeDesc,
                tint = if (isLiked) likedTint else iconTint,
                modifier = Modifier.size(24.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = onSkipPrevious != null,
                        onClick = { onSkipPrevious?.invoke() },
                        onLongClick = onLongSkipPrevious,
                    )
                    .alpha(if (onSkipPrevious != null) 1f else 0.38f)
                    .semantics {
                        role = Role.Button
                        contentDescription = previousDesc
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Rounded.SkipPrevious,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
        }

        Surface(
            onClick = onTogglePlay,
            shape = CircleShape,
            color = playContainerColor,
            contentColor = playContentColor,
            modifier =
                Modifier
                    .size(64.dp)
                    .let { if (playPauseFocusRequester != null) it.focusRequester(playPauseFocusRequester) else it }
                    .semantics {
                        contentDescription = playPauseDesc
                    },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isLoading && showLoadingIndicator) {
                    LoadingIndicator(
                        modifier = Modifier.size(32.dp),
                        color = playContentColor,
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = playContentColor,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = onSkipNext != null,
                        onClick = { onSkipNext?.invoke() },
                        onLongClick = onLongSkipNext,
                    )
                    .alpha(if (onSkipNext != null) 1f else 0.38f)
                    .semantics {
                        role = Role.Button
                        contentDescription = nextDesc
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Rounded.SkipNext,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
        }

        IconButton(
            onClick = { onAddToPlaylist?.invoke() },
            enabled = onAddToPlaylist != null,
            modifier = Modifier.size(48.dp).alpha(if (onAddToPlaylist != null) 1f else 0.38f),
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.AddCircle,
                contentDescription = addToPlaylistDesc,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
