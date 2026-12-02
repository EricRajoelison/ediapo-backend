package fr.ediapo.backend.service;

import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.model.dto.SongDTO;
import org.springframework.stereotype.Service;

@Service
public class SongServiceImpl implements SongService {

	private final SongSource songSource;

	SongServiceImpl(SongSource songSource) {
		this.songSource = songSource;
	}

	@Override
	public SongDTO getSongByNumber(String number) {
		return songSource.findSong(number);
	}
}
