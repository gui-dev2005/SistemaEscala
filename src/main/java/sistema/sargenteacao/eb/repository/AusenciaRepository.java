package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.Ausencia;
import sistema.sargenteacao.eb.model.Militar; // NOVO IMPORT (se já não existir)
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AusenciaRepository extends JpaRepository<Ausencia, Long> {

    // ... (métodos existentes: findByDataFimAfterOrderByDataInicioAsc, isMilitarAusenteEmData, findByMotivoAndDataFimBetween, findMilitaresAusentesNaData) ...
    List<Ausencia> findByDataFimAfterOrderByDataInicioAsc(LocalDate dataReferencia);
    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN TRUE ELSE FALSE END FROM Ausencia a WHERE a.militar.id = :militarId AND :data BETWEEN a.dataInicio AND a.dataFim")
    boolean isMilitarAusenteEmData(@Param("militarId") Long militarId, @Param("data") LocalDate data);
    List<Ausencia> findByMotivoAndDataFimBetween(String motivo, LocalDate inicio, LocalDate fim);
    @Query("SELECT a.militar.id FROM Ausencia a WHERE a.militar IS NOT NULL AND :data BETWEEN a.dataInicio AND a.dataFim")
    List<Long> findMilitaresAusentesNaData(@Param("data") LocalDate data);


    // **** NOVO MÉTODO ****
    /**
     * Encontra todas as Ausencia associadas a um Militar específico pelo ID.
     */
    List<Ausencia> findByMilitarId(Long militarId);

    // Ou, se preferir usar a entidade:
    // List<Ausencia> findByMilitar(Militar militar);
}