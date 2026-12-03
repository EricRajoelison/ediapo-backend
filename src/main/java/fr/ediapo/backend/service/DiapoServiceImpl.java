package fr.ediapo.backend.service;

import fr.ediapo.backend.exception.DiapoNotFoundException;
import fr.ediapo.backend.mapper.DiapoMapper;
import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.DiapoRequest;
import fr.ediapo.backend.model.entity.Diapo;
import fr.ediapo.backend.repository.DiapoRepository;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class DiapoServiceImpl implements DiapoService {

	// 128 random bits, URL-safe: unguessable, never derived from the internal id.
	private static final int LINK_BYTES = 16;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final DiapoRepository repository;

	DiapoServiceImpl(DiapoRepository repository) {
		this.repository = repository;
	}

	@Override
	@Transactional
	public DiapoDTO create(DiapoRequest request) {
		Diapo diapo = new Diapo(newLink(), request.titre().strip(), request.liturgie(), request.dateCulte(),
				request.couleurTheme().toUpperCase());
		return DiapoMapper.toDto(repository.save(diapo));
	}

	@Override
	@Transactional(readOnly = true)
	public DiapoDTO get(String lien) {
		return DiapoMapper.toDto(find(lien));
	}

	@Override
	@Transactional
	public DiapoDTO update(String lien, DiapoRequest request) {
		Diapo diapo = find(lien);
		diapo.update(request.titre().strip(), request.liturgie(), request.dateCulte(),
				request.couleurTheme().toUpperCase());
		return DiapoMapper.toDto(repository.save(diapo));
	}

	private Diapo find(String lien) {
		return repository.findByLien(lien).orElseThrow(() -> new DiapoNotFoundException(lien));
	}

	private static String newLink() {
		byte[] bytes = new byte[LINK_BYTES];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
