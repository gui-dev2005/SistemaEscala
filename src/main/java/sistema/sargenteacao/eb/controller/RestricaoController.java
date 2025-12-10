package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.dto.RestricaoServicoDTO;
import sistema.sargenteacao.eb.dto.MilitarDTO;
import sistema.sargenteacao.eb.dto.TipoServicoDTO;
import sistema.sargenteacao.eb.service.RestricaoService;
import sistema.sargenteacao.eb.service.CadastroService;
import sistema.sargenteacao.eb.service.TipoServicoService; // AGORA RESOLVE O ERRO
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.util.List;

@Controller
@RequestMapping("/restricoes")
public class RestricaoController {

    @Autowired
    private RestricaoService restricaoService;

    @Autowired
    private CadastroService cadastroService; 

    // Dependência de TipoServicoService resolvida pelo novo arquivo
    @Autowired
    private TipoServicoService tipoServicoService; 

    /**
     * Mapeia para /restricoes e exibe a página.
     */
    @GetMapping
    public String listarRestricoes(Model model) {
        // 1. Busca lista de restrições
        List<RestricaoServicoDTO> restricoes = restricaoService.findAllRestricoes();
        model.addAttribute("restricoes", restricoes);

        // 2. Busca militares para o dropdown
        List<MilitarDTO> militares = cadastroService.findAllMilitares();
        model.addAttribute("militares", militares);

        // 3. Busca serviços para o dropdown
        List<TipoServicoDTO> servicos = tipoServicoService.findAllServicos();
        model.addAttribute("servicos", servicos);

        // 4. Inicializa o DTO para o formulário
        if (!model.containsAttribute("restricaoDTO")) {
            model.addAttribute("restricaoDTO", new RestricaoServicoDTO());
        }

        return "restricoes-servico";
    }
    
    /**
     * Salva a nova restrição.
     */
    @PostMapping("/salvar")
    public String salvarRestricao(@Valid @ModelAttribute("restricaoDTO") RestricaoServicoDTO dto, 
                                 BindingResult result, 
                                 RedirectAttributes attributes) {
        
        if (result.hasErrors()) {
            attributes.addFlashAttribute("org.springframework.validation.BindingResult.restricaoDTO", result);
            attributes.addFlashAttribute("restricaoDTO", dto);
            attributes.addFlashAttribute("mensagemErro", "Erro de validação ao salvar a restrição. Verifique todos os campos.");
            return "redirect:/restricoes";
        }
        
        try {
            restricaoService.saveRestricao(dto);
            attributes.addFlashAttribute("mensagemSucesso", "Regra de restrição salva com sucesso.");
        } catch (IllegalArgumentException e) {
            attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro interno ao salvar a restrição.");
            e.printStackTrace();
        }

        return "redirect:/restricoes";
    }
    
    /**
     * Deleta uma restrição.
     */
    @GetMapping("/excluir/{id}")
    public String excluirRestricao(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            restricaoService.deleteRestricao(id);
            attributes.addFlashAttribute("mensagemSucesso", "Regra de restrição excluída com sucesso.");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao excluir a restrição: " + e.getMessage());
        }
        return "redirect:/restricoes";
    }
}