package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.Escala;
import sistema.sargenteacao.eb.model.Militar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import sistema.sargenteacao.eb.model.TipoServico; // NOVO IMPORT (ou verificar se já existe)
import java.util.List;
import java.util.Optional;

@Repository
public interface EscalaRepository extends JpaRepository<Escala, Long> {

    // ... (métodos existentes) ...
    List<Escala> findByDataServicoBetweenOrderByDataServicoAsc(LocalDate dataInicio, LocalDate dataFim);
    List<Escala> findByDataServico(LocalDate data);
    // List<Escala> findAllByTipoServicoId(Long tipoServicoId); // Este busca a entidade inteira
    boolean existsByMilitarIdAndDataServico(Long militarId, LocalDate data);
    List<Escala> findByMilitarIdAndDataServicoBetween(Long militarId, LocalDate dataInicio, LocalDate dataFim);
    @Query("SELECT e FROM Escala e WHERE e.militar IS NULL AND e.observacao = '(Vago por Ausência)' AND e.dataServico BETWEEN :inicio AND :fim")
    List<Escala> findVagasPorAusenciaNoPeriodo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
    @Query("SELECT e.militar.id FROM Escala e WHERE e.militar IS NOT NULL AND e.dataServico = :data")
    List<Long> findMilitaresEmServicoNaData(@Param("data") LocalDate data);
    List<Escala> findByMilitar(Militar militar);
    List<Escala> findByMilitarId(Long militarId);
    @Query("SELECT e FROM Escala e WHERE e.militar.id = :militarId AND e.dataServico >= :dataReferencia")
    List<Escala> findFutureByMilitarId(@Param("militarId") Long militarId, @Param("dataReferencia") LocalDate dataReferencia);
    boolean existsByTipoServicoId(Long tipoServicoId); // Já adicionado antes


    // **** NOVO MÉTODO ****
    /**
     * Encontra todas as Escala associadas a um TipoServico específico pelo ID.
     */
    List<Escala> findByTipoServicoId(Long tipoServicoId);

    Optional<Escala> findByDataServicoAndTipoServicoAndMilitarIsNotNull(LocalDate dataServico, TipoServico tipoServico);

}