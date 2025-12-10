package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.service.ConfiguracaoService;
import sistema.sargenteacao.eb.service.CadastroService; // Usar CadastroService para buscar militares
import sistema.sargenteacao.eb.dto.TipoServicoDTO;
import sistema.sargenteacao.eb.model.TipoServico;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/configuracoes")
public class ConfiguracaoController {

    @Autowired private ConfiguracaoService configuracaoService;
    
    // Precisamos listar os militares para o checkbox
    @Autowired private CadastroService cadastroService; 

    @GetMapping
    public String configuracoes(
            @RequestParam(required = false) String aba, 
            @RequestParam(required = false) String openModal,
            Model model) {
            
        model.addAttribute("tiposServico", configuracaoService.findAllTiposServico());
        
        // Envia TODOS os militares para popular os checkboxes no modal
        model.addAttribute("todosMilitares", cadastroService.findAllMilitares());
        
        model.addAttribute("abaAtiva", aba != null ? aba : "servicos");
        
        if (!model.containsAttribute("tipoServicoDTO")) {
            model.addAttribute("tipoServicoDTO", new TipoServicoDTO());
        }
        
        if (openModal != null) {
            model.addAttribute("openModal", openModal);
        }
        
        return "configuracoes";
    }

    @PostMapping("/servicos/salvar")
    public String salvarServico(@ModelAttribute TipoServicoDTO tipoServicoDTO, 
                              BindingResult result, // Adicione se tiver validação @Valid
                              RedirectAttributes attributes) {
        try {
            configuracaoService.saveTipoServico(tipoServicoDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Serviço salvo com sucesso!");
        } catch (Exception e) {
            e.printStackTrace();
            attributes.addFlashAttribute("mensagemErro", "Erro ao salvar: " + e.getMessage());
        }
        return "redirect:/configuracoes";
    }

    @GetMapping("/servicos/editar/{id}")
    public String editarServico(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            // Lógica movida para o Service ou adaptada aqui
            // O ideal seria ter um método no Service que retorna o DTO já preenchido
            // Para simplificar, vou redirecionar com um param que o front entende ou usar flash attributes complexos
            // Mas a melhor forma é usar o modal via JS ou recarregar a pagina com o objeto no model.
            
            // Vamos simplificar: Ao clicar em editar, recarregamos a página com o modal aberto e o objeto preenchido
            TipoServicoDTO dto = configuracaoService.findDtoById(id);
            attributes.addFlashAttribute("tipoServicoDTO", dto);
            attributes.addAttribute("openModal", "modal-novo-servico"); // Força abertura do modal
            return "redirect:/configuracoes";
            
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao buscar serviço.");
            return "redirect:/configuracoes";
        }
    }

    @GetMapping("/servicos/excluir/{id}")
    public String excluirServico(@PathVariable Long id, RedirectAttributes attributes) {
        configuracaoService.deleteTipoServico(id);
        attributes.addFlashAttribute("mensagemSucesso", "Serviço excluído.");
        return "redirect:/configuracoes";
    }
    
    @PostMapping("/hierarquia/salvar")
    public String salvarHierarquia(@RequestParam java.util.Map<String, String> formParams, RedirectAttributes attributes) {
        configuracaoService.atualizarHierarquia(formParams);
        attributes.addFlashAttribute("mensagemSucesso", "Prioridades de escala atualizadas.");
        attributes.addAttribute("aba", "hierarquia");
        return "redirect:/configuracoes";
    }
}