package fr.ediapo.backend.service;

import fr.ediapo.backend.exception.DiapoNotFoundException;
import fr.ediapo.backend.exception.EtapeNotFoundException;
import fr.ediapo.backend.exception.EtapeTypeNotAvailableException;
import fr.ediapo.backend.exception.InvalidEtapeOrderException;
import fr.ediapo.backend.exception.InvalidEtapePositionException;
import fr.ediapo.backend.exception.InvalidEtapeTypeException;
import fr.ediapo.backend.mapper.DiapoMapper;
import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.EtapeContentRequest;
import fr.ediapo.backend.model.dto.EtapeDTO;
import fr.ediapo.backend.model.dto.EtapeOrderRequest;
import fr.ediapo.backend.model.dto.EtapeRequest;
import fr.ediapo.backend.model.dto.EtapeType;
import fr.ediapo.backend.model.entity.Diapo;
import fr.ediapo.backend.model.entity.Etape;
import fr.ediapo.backend.repository.DiapoRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EtapeServiceImpl implements EtapeService {

	private final DiapoRepository repository;

	EtapeServiceImpl(DiapoRepository repository) {
		this.repository = repository;
	}

	@Override
	@Transactional
	public EtapeDTO add(String lien, EtapeRequest request) {
		Diapo diapo = findDiapo(lien);
		EtapeType type = requireAvailableType(request.type());
		String contenu = EtapeContentValidator.validate(type, request.contenu()).toString();
		Etape etape;
		try {
			etape = diapo.addEtape(type.code(), contenu, request.position());
		} catch (IllegalArgumentException e) {
			throw new InvalidEtapePositionException(request.position());
		}
		// Flush so the new row is written (and any failure surfaces) inside this transaction.
		repository.saveAndFlush(diapo);
		return DiapoMapper.toDto(etape);
	}

	@Override
	@Transactional
	public EtapeDTO updateContent(String lien, String etapeId, EtapeContentRequest request) {
		Etape etape = findEtape(findDiapo(lien), etapeId);
		EtapeType type = EtapeType.fromCode(etape.getType()).orElseThrow();
		etape.setContenu(EtapeContentValidator.validate(type, request.contenu()).toString());
		return DiapoMapper.toDto(etape);
	}

	@Override
	@Transactional
	public void delete(String lien, String etapeId) {
		Diapo diapo = findDiapo(lien);
		diapo.removeEtape(findEtape(diapo, etapeId));
	}

	@Override
	@Transactional
	public DiapoDTO reorder(String lien, EtapeOrderRequest request) {
		Diapo diapo = findDiapo(lien);
		List<String> ids = request.etapes();
		if (ids == null) {
			throw new InvalidEtapeOrderException("missing list");
		}
		List<UUID> references;
		try {
			references = ids.stream().map(UUID::fromString).toList();
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new InvalidEtapeOrderException("malformed id");
		}
		try {
			diapo.reorderEtapes(references);
		} catch (IllegalArgumentException e) {
			throw new InvalidEtapeOrderException(e.getMessage());
		}
		return DiapoMapper.toDto(diapo);
	}

	private static EtapeType requireAvailableType(String code) {
		EtapeType type = EtapeType.fromCode(code).orElseThrow(() -> new InvalidEtapeTypeException(code));
		if (!type.isAvailable()) {
			throw new EtapeTypeNotAvailableException(code);
		}
		return type;
	}

	private Diapo findDiapo(String lien) {
		return repository.findByLien(lien).orElseThrow(() -> new DiapoNotFoundException(lien));
	}

	private static Etape findEtape(Diapo diapo, String etapeId) {
		UUID reference;
		try {
			reference = UUID.fromString(etapeId);
		} catch (IllegalArgumentException e) {
			throw new EtapeNotFoundException(etapeId);
		}
		return diapo.findEtape(reference).orElseThrow(() -> new EtapeNotFoundException(etapeId));
	}
}
