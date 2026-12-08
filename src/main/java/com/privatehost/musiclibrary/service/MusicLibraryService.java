package com.privatehost.musiclibrary.service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.privatehost.musiclibrary.config.MusicLibraryProperties;
import com.privatehost.musiclibrary.model.TrackMetadata;

@Service
public class MusicLibraryService {
    private static final Logger log = LoggerFactory.getLogger(MusicLibraryService.class);

    private final MusicLibraryProperties properties;

    public MusicLibraryService(MusicLibraryProperties properties) {
        this.properties = properties;
    }

    public List<TrackMetadata> listTracks() {
        Path libraryPath = Path.of(properties.path()).toAbsolutePath().normalize();
        if (!Files.isDirectory(libraryPath)) {
            log.warn("Music directory does not exist: {}", libraryPath);
            return List.of();
        }

        List<TrackMetadata> tracks = new ArrayList<>();
        try (var files = Files.walk(libraryPath)) {
            files.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".mp3"))
                .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                .forEach(path -> readTrack(path).ifPresent(tracks::add));
        } catch (IOException exception) {
            log.error("Could not scan music directory: {}", libraryPath, exception);
        }
        return tracks;
    }

    public Optional<Resource> findAudio(String id) {
        return listTracks().stream()
            .filter(track -> track.id().equals(id))
            .findFirst()
            .map(track -> new FileSystemResource(findPathById(id)));
    }

    public Optional<byte[]> findArtwork(String id) {
        Path path = findPathById(id);
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            AudioFile audioFile = AudioFileIO.read(path.toFile());
            Tag tag = audioFile.getTag();
            if (tag == null) {
                return Optional.empty();
            }
            Artwork artwork = tag.getFirstArtwork();
            return artwork == null ? Optional.empty() : Optional.of(artwork.getBinaryData());
        } catch (Exception exception) {
            log.error("Could not read artwork for {}", path, exception);
            return Optional.empty();
        }
    }

    private Optional<TrackMetadata> readTrack(Path path) {
        String title = null;
        String artist = null;
        String album = null;

        try {
            AudioFile audioFile = AudioFileIO.read(path.toFile());
            Tag tag = audioFile.getTag();
            if (tag != null) {
                title = blankIfMissing(tag.getFirst(FieldKey.TITLE));
                artist = blankIfMissing(tag.getFirst(FieldKey.ARTIST));
                album = blankIfMissing(tag.getFirst(FieldKey.ALBUM));
            }
        } catch (Exception exception) {
            log.warn("Could not read MP3 metadata for {}", path, exception);
        }

        if (title == null) {
            title = removeMp3Extension(path.getFileName().toString());
        }

        String id = createId(path);
        try {
            return Optional.of(new TrackMetadata(
                id,
                title,
                artist,
                album,
                path.getFileName().toString(),
                Files.size(path),
                "/api/tracks/" + id + "/artwork",
                "/api/tracks/" + id + "/audio"
            ));
        } catch (IOException exception) {
            log.error("Could not read MP3 file size for {}", path, exception);
            return Optional.empty();
        }
    }

    private Path findPathById(String id) {
        Path libraryPath = Path.of(properties.path()).toAbsolutePath().normalize();
        try (var files = Files.walk(libraryPath)) {
            return files.filter(Files::isRegularFile)
                .filter(path -> createId(path).equals(id))
                .findFirst()
                .orElse(libraryPath.resolve("missing.mp3"));
        } catch (IOException exception) {
            log.error("Could not find MP3 with id {}", id, exception);
            return libraryPath.resolve("missing.mp3");
        }
    }

    private String createId(Path path) {
        try {
            String absolutePath = path.toAbsolutePath().normalize().toString();
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(absolutePath.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private String blankIfMissing(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String removeMp3Extension(String fileName) {
        int extensionStart = fileName.toLowerCase().lastIndexOf(".mp3");
        return extensionStart > 0 ? fileName.substring(0, extensionStart) : fileName;
    }
}
