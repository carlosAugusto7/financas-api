package com.financas.sistema.config;

import com.financas.sistema.domain.enums.PerfilUsuario;
import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@Profile("dev")
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final TransacaoRepository transacaoRepository;
    private final PerfilFinanceiroRepository perfilFinanceiroRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(UsuarioRepository usuarioRepository,
                      TransacaoRepository transacaoRepository,
                      PerfilFinanceiroRepository perfilFinanceiroRepository,
                      PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.transacaoRepository = transacaoRepository;
        this.perfilFinanceiroRepository = perfilFinanceiroRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            Usuario carlos = new Usuario();
            carlos.setNome("Carlos");
            carlos.setEmail("carlos@email.com");
            carlos.setSenha(passwordEncoder.encode("123456"));
            carlos.setPerfil(PerfilUsuario.ADMIN);

            Usuario cecilia = new Usuario();
            cecilia.setNome("Cecília");
            cecilia.setEmail("cecilia@email.com");
            cecilia.setSenha(passwordEncoder.encode("123456"));
            cecilia.setPerfil(PerfilUsuario.USER);

            usuarioRepository.saveAll(List.of(carlos, cecilia));

            if (transacaoRepository.count() == 0) {
                Transacao t1 = new Transacao();
                t1.setDescricao("Supermercado Guanabara");
                t1.setValor(new BigDecimal("485.90"));
                t1.setBancoOrigem("Itaú");
                t1.setCategoria("Supermercado");
                t1.setClassificacao(TipoClassificacao.NECESSARIO);
                t1.setDataTransacao(LocalDateTime.now().minusDays(3));
                t1.setTitular(carlos);
                t1.setCompartilhada(true);
                t1.setRespondidoPor(carlos);

                Transacao t2 = new Transacao();
                t2.setDescricao("iFood Burger King");
                t2.setValor(new BigDecimal("89.90"));
                t2.setBancoOrigem("Nubank");
                t2.setCategoria("Restaurante");
                t2.setClassificacao(TipoClassificacao.VONTADE_PROPRIA);
                t2.setDataTransacao(LocalDateTime.now().minusDays(2));
                t2.setTitular(carlos);
                t2.setCompartilhada(true);
                t2.setRespondidoPor(cecilia);

                Transacao t3 = new Transacao();
                t3.setDescricao("Padaria Pão Quente");
                t3.setValor(new BigDecimal("42.30"));
                t3.setBancoOrigem("Itaú");
                t3.setCategoria("Supermercado");
                t3.setClassificacao(TipoClassificacao.PENDENTE);
                t3.setDataTransacao(LocalDateTime.now().minusHours(5));
                t3.setTitular(carlos);
                t3.setCompartilhada(true);
                t3.setPerguntaIa("Compra de R$ 42,30 na 'Padaria Pão Quente'. Foi compra necessária ou vontade própria?");

                transacaoRepository.saveAll(List.of(t1, t2, t3));
            }

            if (perfilFinanceiroRepository.count() == 0) {
                PerfilFinanceiro perfil = new PerfilFinanceiro(
                        null,
                        new BigDecimal("5500.00"),
                        new BigDecimal("2200.00"),
                        new BigDecimal("1000.00"),
                        "Reserva de Emergência",
                        new BigDecimal("15000.00"),
                        new BigDecimal("4200.00")
                );
                perfil.setTitular(carlos);
                perfil.setCompartilhada(true);
                perfilFinanceiroRepository.save(perfil);
            }
        }
    }
}