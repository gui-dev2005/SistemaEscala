package sistema.sargenteacao.eb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import sistema.sargenteacao.eb.model.ApoioHistorico;
import sistema.sargenteacao.eb.model.Militar;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApoioHistoricoRepository extends JpaRepository<ApoioHistorico, Long> {

    // --- MÉTODOS DE BUSCA PADRÃO ---

    // Este é o método que estava faltando e causou o erro no CadastroService
    List<ApoioHistorico> findByMilitarId(Long militarId);

    // Busca pela entidade completa (útil para outros serviços)
    List<ApoioHistorico> findByMilitar(Militar militar);

    // Mantido para compatibilidade caso algum código antigo ainda tente buscar por nome específico
    Optional<ApoioHistorico> findByMilitarAndApoioNome(Militar militar, String apoioNome);

    // --- LÓGICA DO FIFO GLOBAL (ESSENCIAL PARA O APOIO SERVICE) ---
    
    // Pega a MAIOR data de todas (última vez que trabalhou em qualquer coisa)
    @Query("SELECT MAX(h.ultimaData) FROM ApoioHistorico h WHERE h.militar = :militar")
    LocalDate findUltimaDataGlobal(@Param("militar") Militar militar);
}