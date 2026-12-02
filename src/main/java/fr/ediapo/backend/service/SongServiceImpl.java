package fr.ediapo.backend.service;

import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SongServiceImpl implements SongService {

	private final SongSource songSource;

	SongServiceImpl(SongSource songSource) {
		this.songSource = songSource;
	}

	@Override
	public SongDTO getSong(SongType type, String number, List<Integer> verses) {
		return songSource.findSong(type, number, verses);
	}
}
