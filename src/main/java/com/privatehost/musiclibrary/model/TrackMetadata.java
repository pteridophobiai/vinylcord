package com.privatehost.musiclibrary.model;

public record TrackMetadata(
    String id,
    String title,
    String artist,
    String album,
    String fileName,
    long sizeBytes,
    String artworkUrl,
    String audioUrl
) {}
