package com.privatehost.musiclibrary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MusicLibraryApplication {
    public static void main(String[] args) throws IOException {
        Files.deleteIfExists(Path.of("logs", "music-library.log"));
        SpringApplication.run(MusicLibraryApplication.class, args);
    }
}
