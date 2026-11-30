package com.financas.sistema.service;

import com.financas.sistema.domain.enums.EscopoDados;
import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.financas.sistema.domain.model.ContaFinanceira;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.DashboardResumoDTO;
import com.financas.sistema.dto.PontoAtencaoDTO;
import com.financas.sistema.dto.SaldoPorContaDTO;
import com.financas.sistema.dto.TransacaoRequestDTO;
import com.financas.sistema.repository.ContaFinanceiraRepository;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaFinanceiraRepository contaRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeminiService geminiService;

    public TransacaoService(
            TransacaoRepository transacaoRepository,
            ContaFinanceiraRepository contaRepository,
            UsuarioRepository usuarioRepository,
            GeminiService geminiService) {
        this.transacaoRepository = transacaoRepository;
        this.contaRepository = contaRepository;
        this.usuarioRepository = usuarioRepository;
        this.geminiService = geminiService;
    }

    @Transactional
    public Transacao registrarNovaTransacao(TransacaoRequestDTO dados, String emailTitular) {
        Usuario titular = buscarUsuario(emailTitular);
        validarDados(dados);

        Transacao transacao = new Transacao();
        transacao.setDescricao(dados.descricao().trim());
        transacao.setValor(dados.valor());
        transacao.setTipo(dados.tipo() != null ? dados.tipo() : TipoTransacao.DESPESA);
        transacao.setStatus(dados.status() != null ? dados.status() : StatusTransacao.PAGO);
        transacao.setDataTransacao(
                dados.dataTransacao() != null ? dados.dataTransacao() : LocalDateTime.now());
        transacao.setDataVencimento(dados.dataVencimento());
        transacao.setParcelaAtual(dados.parcelaAtual());
        transacao.setTotalParcelas(dados.totalParcelas());
        transacao.setTitular(titular);
        transacao.setCompartilhada(dados.compartilhada());
        transacao.setClassificacao(
                transacao.getTipo() == TipoTransacao.RECEITA
                        ? TipoClassificacao.NECESSARIO
                        : TipoClassificacao.PENDENTE);

        if (transacao.getTipo() == TipoTransacao.DESPESA) {
            transacao.setCategoria(geminiService.detectarCategoria(dados.descricao()));
            transacao.setPerguntaIa(geminiService.gerarPerguntaCompra(
                    dados.descricao(), dados.valor()));
        } else {
            transacao.setCategoria("Receita");
        }

        ContaFinanceira conta = null;
        if (dados.contaId() != null) {
            conta = contaRepository.findVisibleById(dados.contaId(), titular.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Conta financeira não encontrada."));
            if (transacao.isCompartilhada() && !conta.isCompartilhada()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Uma transação compartilhada não pode expor uma conta individual.");
            }
            transacao.setConta(conta);
            transacao.setBancoOrigem(
                    dados.bancoOrigem() != null && !dados.bancoOrigem().isBlank()
                            ? dados.bancoOrigem()
                            : conta.getInstituicao());
        } else {
            transacao.setBancoOrigem(dados.bancoOrigem());
        }

        Transacao salva = transacaoRepository.save(transacao);
        if (conta != null && salva.getStatus() == StatusTransacao.PAGO) {
            BigDecimal impacto = salva.getTipo() == TipoTransacao.RECEITA
                    ? salva.getValor()
                    : salva.getValor().negate();
            conta.setSaldoAtual(conta.getSaldoAtual().add(impacto));
            contaRepository.save(conta);
        }
        return salva;
    }

    @Transactional
    public Transacao responderPerguntaIa(
            Long transacaoId, String emailUsuario, TipoClassificacao resposta) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Transacao transacao = transacaoRepository.findVisibleById(transacaoId, usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transação não encontrada."));

        transacao.setClassificacao(resposta);
        transacao.setRespondidoPor(usuario);
        return transacaoRepository.save(transacao);
    }

    @Transactional(readOnly = true)
    public List<Transacao> listarTodas(String emailUsuario, EscopoDados escopo) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return transacaoRepository.findVisibleToTitular(usuario.getId()).stream()
                .filter(transacao -> pertenceAoEscopo(
                        transacao.getTitular().getId(), transacao.isCompartilhada(), usuario.getId(), escopo))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Transacao> listarPendentes(String emailUsuario, EscopoDados escopo) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return transacaoRepository.findVisibleByClassificacao(
                        usuario.getId(), TipoClassificacao.PENDENTE).stream()
                .filter(transacao -> pertenceAoEscopo(
                        transacao.getTitular().getId(), transacao.isCompartilhada(), usuario.getId(), escopo))
                .toList();
    }

    @Transactional(readOnly = true)
    public DashboardResumoDTO obterResumo(String emailUsuario, EscopoDados escopo) {
        Usuario usuario = buscarUsuario(emailUsuario);
        List<Transacao> transacoes = transacaoRepository
                .findVisibleToTitular(usuario.getId()).stream()
                .filter(transacao -> pertenceAoEscopo(
                        transacao.getTitular().getId(), transacao.isCompartilhada(), usuario.getId(), escopo))
                .toList();
        List<ContaFinanceira> contas = contaRepository
                .findVisibleToTitular(usuario.getId()).stream()
                .filter(conta -> pertenceAoEscopo(
                        conta.getTitular().getId(), conta.isCompartilhada(), usuario.getId(), escopo))
                .toList();

        YearMonth mesAtual = YearMonth.now();
        List<Transacao> pagasNoMes = transacoes.stream()
                .filter(transacao -> transacao.getStatus() == StatusTransacao.PAGO)
                .filter(transacao -> transacao.getDataTransacao() != null
                        && YearMonth.from(transacao.getDataTransacao()).equals(mesAtual))
                .toList();

        BigDecimal entradas = totalPorTipo(pagasNoMes, TipoTransacao.RECEITA);
        BigDecimal saidas = totalPorTipo(pagasNoMes, TipoTransacao.DESPESA);

        Map<String, BigDecimal> gastosPorCategoria = new TreeMap<>();
        Map<String, BigDecimal> gastosPorComportamento = new TreeMap<>();
        pagasNoMes.stream()
                .filter(transacao -> transacao.getTipo() == TipoTransacao.DESPESA)
                .forEach(transacao -> {
                    gastosPorCategoria.merge(
                            valorOu(transacao.getCategoria(), "Outros"),
                            transacao.getValor(), BigDecimal::add);
                    gastosPorComportamento.merge(
                            transacao.getClassificacao() != null
                                    ? transacao.getClassificacao().name()
                                    : TipoClassificacao.PENDENTE.name(),
                            transacao.getValor(), BigDecimal::add);
                });

        List<PontoAtencaoDTO> pontos = new ArrayList<>();
        LocalDate hoje = LocalDate.now();
        for (Transacao transacao : transacoes) {
            if (transacao.getTipo() == TipoTransacao.DESPESA
                    && transacao.getClassificacao() == TipoClassificacao.PENDENTE) {
                pontos.add(new PontoAtencaoDTO(
                        transacao.getId(), "IA_PENDENTE", transacao.getDescricao(),
                        transacao.getValor(), transacao.getPerguntaIa(), transacao.getDataVencimento(),
                        transacao.getClassificacao(), transacao.getStatus()));
            }

            if (transacao.getTipo() == TipoTransacao.DESPESA
                    && transacao.getStatus() != StatusTransacao.PAGO) {
                StatusTransacao status = transacao.getStatus();
                if (status == StatusTransacao.PENDENTE
                        && transacao.getDataVencimento() != null
                        && transacao.getDataVencimento().isBefore(hoje)) {
                    status = StatusTransacao.ATRASADO;
                }
                pontos.add(new PontoAtencaoDTO(
                        transacao.getId(), "DESPESA_" + status.name(), transacao.getDescricao(),
                        transacao.getValor(), transacao.getPerguntaIa(), transacao.getDataVencimento(),
                        transacao.getClassificacao(), status));
            }
        }
        pontos.sort(Comparator.comparing(
                PontoAtencaoDTO::dataVencimento,
                Comparator.nullsLast(Comparator.naturalOrder())));

        List<SaldoPorContaDTO> saldos = contas.stream()
                .map(conta -> new SaldoPorContaDTO(
                        conta.getId(), conta.getNome(), conta.getInstituicao(), conta.getTipo(),
                        conta.getSaldoAtual(), conta.getLimiteCartao(), conta.isCompartilhada()))
                .toList();
        BigDecimal saldoTotal = contas.stream()
                .map(conta -> valorOu(conta.getSaldoAtual(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new DashboardResumoDTO(
                saldoTotal,
                entradas,
                saidas,
                entradas.subtract(saidas),
                gastosPorCategoria,
                gastosPorComportamento,
                pontos,
                saldos);
    }

    private BigDecimal totalPorTipo(List<Transacao> transacoes, TipoTransacao tipo) {
        return transacoes.stream()
                .filter(transacao -> transacao.getTipo() == tipo)
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean pertenceAoEscopo(
            Long titularId, boolean compartilhada, Long usuarioId, EscopoDados escopo) {
        boolean doTitular = usuarioId.equals(titularId);
        return switch (escopo) {
            case CONSOLIDADO -> doTitular || compartilhada;
            case INDIVIDUAL -> doTitular && !compartilhada;
            case COMPARTILHADO -> compartilhada;
        };
    }

    private void validarDados(TransacaoRequestDTO dados) {
        if (dados.descricao() == null || dados.descricao().isBlank() || dados.valor() == null
                || dados.valor().signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Descrição e valor positivo são obrigatórios.");
        }
        if (dados.valor().stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "O valor deve ter no máximo duas casas decimais.");
        }
        if ((dados.parcelaAtual() == null) != (dados.totalParcelas() == null)
                || (dados.parcelaAtual() != null
                && (dados.parcelaAtual() < 1
                || dados.totalParcelas() < dados.parcelaAtual()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Informe parcelas válidas (parcela atual e total).");
        }
    }

    private String valorOu(String valor, String padrao) {
        return valor != null && !valor.isBlank() ? valor : padrao;
    }

    private BigDecimal valorOu(BigDecimal valor, BigDecimal padrao) {
        return valor != null ? valor : padrao;
    }

    private Usuario buscarUsuario(String emailUsuario) {
        return usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuário autenticado não encontrado."));
    }
}
