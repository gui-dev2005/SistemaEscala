package sistema.sargenteacao.eb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sistema.sargenteacao.eb.model.EscalaHistorico;
import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.TipoServico;
import java.util.Optional;
import java.util.List;

@Repository
public interface EscalaHistoricoRepository extends JpaRepository<EscalaHistorico, Long> {

    // O método antigo vai dar erro de lógica se usado, substitua por este:
    Optional<EscalaHistorico> findByMilitarAndTipoServicoAndTipoEscala(Militar militar, TipoServico tipoServico, String tipoEscala);

    // Para buscar listas (caso precise)
    List<EscalaHistorico> findByMilitarInAndTipoServicoAndTipoEscala(List<Militar> militares, TipoServico tipoServico, String tipoEscala);
    
    void deleteByTipoServicoId(Long tipoServicoId);

    List<EscalaHistorico> findByMilitarId(Long militarId);
}