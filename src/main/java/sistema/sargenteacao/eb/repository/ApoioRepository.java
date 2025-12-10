package sistema.sargenteacao.eb.repository;

import sistema.sargenteacao.eb.model.Apoio;
import sistema.sargenteacao.eb.model.Militar; // NOVO IMPORT
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ApoioRepository extends JpaRepository<Apoio, Long> {

    @Query("SELECT m.id FROM Apoio a JOIN a.militaresEscalados m WHERE :data BETWEEN a.dataInicio AND a.dataFim")
    List<Long> findMilitaresEmApoioNaData(@Param("data") LocalDate data);

    List<Apoio> findAllByOrderByDataInicioDesc();

    List<Apoio> findAllByDataInicio(LocalDate data); // Método que adicionamos antes

    // **** NOVO MÉTODO ****
    /**
     * Encontra todos os Apoio que têm um Militar específico em sua lista de escalados.
     */
    List<Apoio> findByMilitaresEscaladosContains(Militar militar);
}