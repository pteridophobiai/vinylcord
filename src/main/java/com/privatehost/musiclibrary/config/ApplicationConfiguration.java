package com.privatehost.musiclibrary.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MusicLibraryProperties.class)
public class ApplicationConfiguration {}
