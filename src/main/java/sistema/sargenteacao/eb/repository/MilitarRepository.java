package sistema.sargenteacao.eb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sistema.sargenteacao.eb.model.Militar;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface MilitarRepository extends JpaRepository<Militar, Long> {

    boolean existsByMatricula(String matricula);

    // REMOVIDO: findByTipoMilitarAndDataIncorporacaoBetween
    // REMOVIDO: findByTipoMilitar

    // Mantido pois filtra apenas por data
    List<Militar> findByDataIncorporacaoBetween(LocalDate inicioAno, LocalDate fimAno);
    
    List<Militar> findAllBySituacao(String situacao); 
}