package sistema.sargenteacao.eb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sistema.sargenteacao.eb.model.MissaoHistorico;
import sistema.sargenteacao.eb.model.Militar;
import java.util.Optional;
import java.util.List;

@Repository
public interface MissaoHistoricoRepository extends JpaRepository<MissaoHistorico, Long> {
    Optional<MissaoHistorico> findByMilitarAndMissaoNome(Militar militar, String missaoNome);
    List<MissaoHistorico> findByMilitarId(Long militarId);
}