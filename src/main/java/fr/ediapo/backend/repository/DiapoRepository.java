package fr.ediapo.backend.repository;

import fr.ediapo.backend.model.entity.Diapo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiapoRepository extends JpaRepository<Diapo, Long> {

	Optional<Diapo> findByLien(String lien);
}
