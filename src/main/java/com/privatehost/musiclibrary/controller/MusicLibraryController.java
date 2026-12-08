package com.privatehost.musiclibrary.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.privatehost.musiclibrary.model.TrackMetadata;
import com.privatehost.musiclibrary.service.MusicLibraryService;

@RestController
public class MusicLibraryController {
    private static final Logger log = LoggerFactory.getLogger(MusicLibraryController.class);

    private final MusicLibraryService musicLibraryService;

    public MusicLibraryController(MusicLibraryService musicLibraryService) {
        this.musicLibraryService = musicLibraryService;
    }

    @GetMapping("/api/tracks")
    public java.util.List<TrackMetadata> tracks() {
        return musicLibraryService.listTracks();
    }

    @GetMapping("/api/tracks/{id}/audio")
    public ResponseEntity<Resource> audio(@PathVariable String id) {
        return musicLibraryService.findAudio(id)
            .filter(Resource::exists)
            .map(resource -> {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.parseMediaType("audio/mpeg"));
                headers.setContentDisposition(ContentDisposition.inline().filename(resource.getFilename()).build());
                headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
                return ResponseEntity.ok().headers(headers).body(resource);
            })
            .orElseGet(() -> {
                log.warn("Requested unknown MP3 id: {}", id);
                return ResponseEntity.notFound().build();
            });
    }

    @GetMapping("/api/tracks/{id}/artwork")
    public ResponseEntity<byte[]> artwork(@PathVariable String id) {
        return musicLibraryService.findArtwork(id)
            .map(bytes -> ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .contentType(MediaType.IMAGE_JPEG)
                .body(bytes))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.NO_CONTENT).build());
    }
}
