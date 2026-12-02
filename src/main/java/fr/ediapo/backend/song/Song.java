package fr.ediapo.backend.song;

import java.util.List;

public record Song(String number, String title, List<Verse> verses) {
}
