package com.privatehost.musiclibrary.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "music.library")
public record MusicLibraryProperties(String path) {}
