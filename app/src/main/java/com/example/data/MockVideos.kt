package com.example.data

import com.example.R
import com.example.model.SubtitleStatus
import com.example.model.VideoItem
import com.example.model.ViewingProgress

object MockVideos {
    val initialVideos: List<VideoItem> = listOf(
        VideoItem(
            id = "vid_ep01",
            title = "English Conversation – Episode 01",
            durationLabel = "24:10",
            currentTimeLabel = "12:35",
            lastWatchedLabel = "Last watched: 12:35",
            metaLabel = "MP4 • Last watched: 12:35",
            subtitleStatus = SubtitleStatus.READY,
            viewingProgress = ViewingProgress.IN_PROGRESS,
            progressPercent = 52,
            thumbnailRes = R.drawable.img_thumb_conversation_ep01_1798645576727,
            isContinueLearning = true,
        ),
        VideoItem(
            id = "vid_office",
            title = "Office Conversations – Episode 01",
            durationLabel = "18:45",
            currentTimeLabel = "18:45",
            lastWatchedLabel = "Last watched: Yesterday",
            metaLabel = "MP4 • Last watched: Yesterday",
            subtitleStatus = SubtitleStatus.READY,
            viewingProgress = ViewingProgress.COMPLETED,
            progressPercent = 100,
            thumbnailRes = R.drawable.img_thumb_office_1798645576716,
        ),
        VideoItem(
            id = "vid_nature",
            title = "BBC Earth – Nature",
            durationLabel = "12:20",
            currentTimeLabel = "00:00",
            lastWatchedLabel = "Added 2 days ago",
            metaLabel = "MP4 • Added 2 days ago",
            subtitleStatus = SubtitleStatus.READY,
            viewingProgress = ViewingProgress.NOT_STARTED,
            progressPercent = 0,
            thumbnailRes = R.drawable.img_thumb_nature_1798645577609,
        ),
        VideoItem(
            id = "vid_conv_needed",
            title = "English Conversation",
            durationLabel = "20:15",
            currentTimeLabel = "00:00",
            lastWatchedLabel = "Added 3 days ago",
            metaLabel = "MP4 • Added 3 days ago",
            subtitleStatus = SubtitleStatus.NEEDED,
            viewingProgress = ViewingProgress.NOT_STARTED,
            progressPercent = 0,
            thumbnailRes = R.drawable.img_thumb_conversation_ep01_1798645576727,
        ),
        VideoItem(
            id = "vid_travel",
            title = "Travel Vlog",
            durationLabel = "15:30",
            currentTimeLabel = "00:00",
            lastWatchedLabel = "Added 1 week ago",
            metaLabel = "MP4 • Added 1 week ago",
            subtitleStatus = SubtitleStatus.READY,
            viewingProgress = ViewingProgress.NOT_STARTED,
            progressPercent = 0,
            thumbnailRes = R.drawable.img_thumb_travel_1798645576849,
        ),
    )
}
