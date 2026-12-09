package fr.ediapo.backend.controller;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.EtapeContentRequest;
import fr.ediapo.backend.model.dto.EtapeDTO;
import fr.ediapo.backend.model.dto.EtapeOrderRequest;
import fr.ediapo.backend.model.dto.EtapeRequest;
import fr.ediapo.backend.service.EtapeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diapos/{lien}/etapes")
public class EtapeController {

	private final EtapeService etapeService;

	EtapeController(EtapeService etapeService) {
		this.etapeService = etapeService;
	}

	@PostMapping
	ResponseEntity<EtapeDTO> add(@PathVariable String lien, @RequestBody EtapeRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(etapeService.add(lien, request));
	}

	@PutMapping("/ordre")
	ResponseEntity<DiapoDTO> reorder(@PathVariable String lien, @RequestBody EtapeOrderRequest request) {
		return ResponseEntity.ok(etapeService.reorder(lien, request));
	}

	@PutMapping("/{id}")
	ResponseEntity<EtapeDTO> updateContent(@PathVariable String lien, @PathVariable String id,
			@RequestBody EtapeContentRequest request) {
		return ResponseEntity.ok(etapeService.updateContent(lien, id, request));
	}

	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable String lien, @PathVariable String id) {
		etapeService.delete(lien, id);
		return ResponseEntity.noContent().build();
	}
}
