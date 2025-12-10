package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.model.Militar;
import java.time.LocalDate;
import java.util.Comparator;

public class MilitarComparator implements Comparator<Militar> {

    private static final LocalDate MUITO_ANTIGO = LocalDate.now().minusYears(100);

    @Override
    public int compare(Militar m1, Militar m2) {
        // Regra 1: Maior Folga (Data do último serviço mais antiga vem primeiro)
        LocalDate ultimoServico1 = m1.getDataUltimoServico() != null ? m1.getDataUltimoServico() : MUITO_ANTIGO;
        LocalDate ultimoServico2 = m2.getDataUltimoServico() != null ? m2.getDataUltimoServico() : MUITO_ANTIGO;
        int folgaCompare = ultimoServico1.compareTo(ultimoServico2);
        if (folgaCompare != 0) {
            return folgaCompare;
        }

        // Regra 2: Desempate por Tipo (Inferido pelo Posto: EV tem prioridade)
        int tipoCompare = getTipoMilitarPriority(m1) - getTipoMilitarPriority(m2);
        if (tipoCompare != 0) {
            return tipoCompare;
        }

        // Regra 3: Desempate por Antiguidade
        LocalDate incorporacao1 = m1.getDataIncorporacao() != null ? m1.getDataIncorporacao() : LocalDate.MAX;
        LocalDate incorporacao2 = m2.getDataIncorporacao() != null ? m2.getDataIncorporacao() : LocalDate.MAX;
        int incorporacaoCompare = incorporacao1.compareTo(incorporacao2);
        if (incorporacaoCompare != 0) {
            return incorporacaoCompare;
        }

        // Regra 4: Desempate Final por Idade
        LocalDate nascimento1 = m1.getDataNascimento() != null ? m1.getDataNascimento() : LocalDate.MIN;
        LocalDate nascimento2 = m2.getDataNascimento() != null ? m2.getDataNascimento() : LocalDate.MIN;
        return nascimento2.compareTo(nascimento1);
    }

    private int getTipoMilitarPriority(Militar militar) {
        // LÓGICA AJUSTADA: Se o campo foi removido, verificamos se o Posto contém "EV"
        if (militar.getPostoGraduacao() != null && militar.getPostoGraduacao().contains("EV")) {
            return 1; // Prioridade Alta (EV)
        }
        return 2; // Prioridade Baixa (EP/Outros)
    }
}