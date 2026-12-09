package fr.ediapo.backend.controller;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.DiapoRequest;
import fr.ediapo.backend.service.DiapoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diapos")
public class DiapoController {

	private final DiapoService diapoService;

	DiapoController(DiapoService diapoService) {
		this.diapoService = diapoService;
	}

	@PostMapping
	ResponseEntity<DiapoDTO> create(@Valid @RequestBody DiapoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(diapoService.create(request));
	}

	@GetMapping("/{lien}")
	ResponseEntity<DiapoDTO> get(@PathVariable String lien) {
		return ResponseEntity.ok(diapoService.get(lien));
	}

	@PutMapping("/{lien}")
	ResponseEntity<DiapoDTO> update(@PathVariable String lien, @Valid @RequestBody DiapoRequest request) {
		return ResponseEntity.ok(diapoService.update(lien, request));
	}
}
