package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.RestricaoServico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RestricaoServicoRepository extends JpaRepository<RestricaoServico, Long> {

    List<RestricaoServico> findByMilitarId(Long militarId);
    
    boolean existsByMilitarIdAndTipoServicoId(Long militarId, Long tipoServicoId);

    // (Sem alteração neste método)
    List<RestricaoServico> findAllByTipoServicoId(Long tipoServicoId);

    // ** NOVO MÉTODO (para validar regras globais) **
    boolean existsByMilitarIdAndTipoRestricao(Long militarId, String tipoRestricao);
    
    // ** NOVO MÉTODO (para EscalaService buscar regras globais) **
    List<RestricaoServico> findByTipoRestricao(String tipoRestricao);
}