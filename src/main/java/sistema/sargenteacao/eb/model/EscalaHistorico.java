package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "escala_historico", uniqueConstraints = {
    // A regra agora é: Um militar só pode ter UM registro de última data para um serviço E um tipo de escala
    @UniqueConstraint(columnNames = {"militar_id", "tipo_servico_id", "tipo_escala"}) 
})
public class EscalaHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "militar_id", nullable = false)
    private Militar militar;

    @ManyToOne
    @JoinColumn(name = "tipo_servico_id", nullable = false)
    private TipoServico tipoServico;

    @Column(name = "ultima_data", nullable = false)
    private LocalDate ultimaData;

    @Column(name = "tipo_escala", nullable = false)
    private String tipoEscala = "PRETA"; // Valor padrão

    public EscalaHistorico() {}

    // ESTE É O CONSTRUTOR QUE ESTAVA FALTANDO/DANDO ERRO
    public EscalaHistorico(Long id, Militar militar, TipoServico tipoServico, LocalDate ultimaData, String tipoEscala) {
        this.id = id;
        this.militar = militar;
        this.tipoServico = tipoServico;
        this.ultimaData = ultimaData;
        this.tipoEscala = tipoEscala;
    }

    // Getters e Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Militar getMilitar() { return militar; }
    public void setMilitar(Militar militar) { this.militar = militar; }
    public TipoServico getTipoServico() { return tipoServico; }
    public void setTipoServico(TipoServico tipoServico) { this.tipoServico = tipoServico; }
    public LocalDate getUltimaData() { return ultimaData; }
    public void setUltimaData(LocalDate ultimaData) { this.ultimaData = ultimaData; }
    
    public String getTipoEscala() { return tipoEscala; }
    public void setTipoEscala(String tipoEscala) { this.tipoEscala = tipoEscala; }
}