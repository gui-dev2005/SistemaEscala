package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.dto.DestinoDTO;
import sistema.sargenteacao.eb.service.DestinoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.web.bind.annotation.RequestParam; // NOVO IMPORT
import org.springframework.format.annotation.DateTimeFormat; // NOVO IMPORT
import java.time.LocalDate; // NOVO IMPORT
import java.util.List;

@Controller
@RequestMapping("/destino")
public class DestinoController {

    @Autowired
    private DestinoService destinoService;

    /**
     * Mapeia para /destino e exibe a página principal, listando destinos ATIVOS/PENDENTES
     * filtrados pelo range de datas.
     */
    @GetMapping
    public String listarDestinos(Model model,
                                 // **** NOVOS PARÂMETROS ****
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
                                     
        // Passa as datas (podem ser nulas) para o service
        List<DestinoDTO> destinos = destinoService.findAllAtivosOuPendentes(dataInicio, dataFim);
        
        // O HTML espera ${destinosAtivos} 
        model.addAttribute("destinosAtivos", destinos);
        
        // Devolve as datas para preencher o formulário
        LocalDate hoje = LocalDate.now();
        model.addAttribute("dataInicioFiltro", (dataInicio != null) ? dataInicio : hoje);
        model.addAttribute("dataFimFiltro", (dataFim != null) ? dataFim : (dataInicio != null ? dataInicio : hoje));

        if (!model.containsAttribute("destinoDTO")) {
            model.addAttribute("destinoDTO", new DestinoDTO());
        }

        return "destino"; //
    }

    /**
     * Atesta o início de um destino militar (de PENDENTE_INICIO para ATIVO).
     */
    @GetMapping("/atestar-inicio/{id}")
    public String atestarInicio(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            DestinoDTO destino = destinoService.atestarInicio(id);
            attributes.addFlashAttribute("mensagemSucesso", 
                destino.getNomeMilitar() + " iniciou o destino/serviço '" + destino.getDetalhes() + "'.");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao atestar início: " + e.getMessage());
        }
        return "redirect:/destino";
    }

    /**
     * Atesta o fim de um destino militar (de ATIVO para FINALIZADO).
     */
    @GetMapping("/atestar-fim/{id}") 
    public String atestarFim(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            DestinoDTO destino = destinoService.atestarFim(id);
            attributes.addFlashAttribute("mensagemSucesso", 
                destino.getNomeMilitar() + " finalizou o destino/serviço '" + destino.getDetalhes() + "' com sucesso.");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao atestar fim: " + e.getMessage());
        }
        return "redirect:/destino";
    }
}