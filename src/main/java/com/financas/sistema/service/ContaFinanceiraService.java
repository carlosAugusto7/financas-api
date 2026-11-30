package com.financas.sistema.service;

import com.financas.sistema.domain.enums.EscopoDados;
import com.financas.sistema.domain.enums.TipoConta;
import com.financas.sistema.domain.model.ContaFinanceira;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.ContaFinanceiraRequestDTO;
import com.financas.sistema.repository.ContaFinanceiraRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ContaFinanceiraService {

    private final ContaFinanceiraRepository contaRepository;
    private final UsuarioRepository usuarioRepository;

    public ContaFinanceiraService(
            ContaFinanceiraRepository contaRepository,
            UsuarioRepository usuarioRepository) {
        this.contaRepository = contaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ContaFinanceira> listar(String emailUsuario, EscopoDados escopo) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return contaRepository.findVisibleToTitular(usuario.getId()).stream()
                .filter(conta -> pertenceAoEscopo(conta, usuario.getId(), escopo))
                .toList();
    }

    @Transactional
    public ContaFinanceira criar(String emailUsuario, ContaFinanceiraRequestDTO dados) {
        Usuario titular = buscarUsuario(emailUsuario);
        if (dados.nome() == null || dados.nome().isBlank() || dados.tipo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome e tipo da conta são obrigatórios.");
        }
        if (dados.saldoAtual() != null && dados.saldoAtual().stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O saldo deve ter no máximo duas casas decimais.");
        }
        if (dados.limiteCartao() != null && dados.limiteCartao().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O limite do cartão não pode ser negativo.");
        }
        if (dados.tipo() == TipoConta.CARTAO_CREDITO
                && dados.limiteCartao() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o limite do cartão de crédito.");
        }

        ContaFinanceira conta = new ContaFinanceira();
        conta.setNome(dados.nome().trim());
        conta.setInstituicao(dados.instituicao());
        conta.setTipo(dados.tipo());
        conta.setSaldoAtual(dados.saldoAtual() != null ? dados.saldoAtual() : BigDecimal.ZERO);
        conta.setLimiteCartao(dados.limiteCartao());
        conta.setTitular(titular);
        conta.setCompartilhada(dados.compartilhada());
        return contaRepository.save(conta);
    }

    private boolean pertenceAoEscopo(ContaFinanceira conta, Long titularId, EscopoDados escopo) {
        boolean doTitular = titularId.equals(conta.getTitular().getId());
        return switch (escopo) {
            case CONSOLIDADO -> doTitular || conta.isCompartilhada();
            case INDIVIDUAL -> doTitular && !conta.isCompartilhada();
            case COMPARTILHADO -> conta.isCompartilhada();
        };
    }

    private Usuario buscarUsuario(String emailUsuario) {
        return usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuário autenticado não encontrado."));
    }
}
