package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.DestinoMilitar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query; 
import org.springframework.data.repository.query.Param; 
import java.time.LocalDateTime; 
import java.util.List;
import java.util.Optional; // NOVO IMPORT
import org.springframework.data.jpa.repository.Modifying; 
import org.springframework.transaction.annotation.Transactional; 

@Repository
public interface DestinoRepository extends JpaRepository<DestinoMilitar, Long> {

    // Método antigo
    List<DestinoMilitar> findByStatusNotOrderByDataHoraInicioPrevistoAsc(String status);
    
    // Método do filtro de data
    @Query("SELECT d FROM DestinoMilitar d WHERE " +
           "d.status != 'FINALIZADO' AND " +
           "d.dataHoraInicioPrevisto < :dataFimRange AND " +
           "d.dataHoraFimPrevisto > :dataInicioRange " +
           "ORDER BY d.dataHoraInicioPrevisto ASC")
    List<DestinoMilitar> findAtivosPendentesInDateRange(
        @Param("dataInicioRange") LocalDateTime dataInicioRange,
        @Param("dataFimRange") LocalDateTime dataFimRange
    );

    // Método para evitar duplicatas de serviço
    boolean existsByIdOrigemAndTipoDestino(Long idOrigem, String tipoDestino);

    // Método para deletar por origem (usado pela Escala e agora pela Ausencia)
    @Modifying 
    @Transactional 
    void deleteByIdOrigemAndTipoDestino(Long idOrigem, String tipoDestino);

    // **** NOVO MÉTODO ****
    /**
     * Encontra um DestinoMilitar específico com base no ID da entidade que o originou
     * (Ex: o ID da Ausencia) e o tipo. Usado para ATUALIZAR um destino.
     */
    Optional<DestinoMilitar> findByIdOrigemAndTipoDestino(Long idOrigem, String tipoDestino);

}