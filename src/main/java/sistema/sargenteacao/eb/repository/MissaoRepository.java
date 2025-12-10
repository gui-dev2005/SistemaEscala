package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.Missao;
import sistema.sargenteacao.eb.model.Militar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface MissaoRepository extends JpaRepository<Missao, Long> {

    List<Missao> findAllByOrderByDataInicioDesc();

    // Query simplificada pois agora a entidade já usa LocalDate
    @Query("SELECT m.id FROM Missao mi JOIN mi.militaresEscalados m WHERE :data >= mi.dataInicio AND :data <= mi.dataFim")
    List<Long> findMilitaresEmMissaoNaData(@Param("data") LocalDate data);

    List<Missao> findByMilitaresEscaladosContains(Militar militar);
}