package br.com.projeto.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import br.com.projeto.model.Categoria;
import br.com.projeto.model.Transacao;
import br.com.projeto.model.enums.TipoTransacao;
import br.com.projeto.repository.CategoriaRepository;
import br.com.projeto.repository.TransacaoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class TransacaoServiceTest {

    @Mock
    private TransacaoRepository transacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private TransacaoService transacaoService;

    @Test
    void deveUsarOrdenacaoPadraoQuandoCampoInvalido() {
        when(transacaoRepository.findAll(any(Sort.class))).thenReturn(List.of());

        transacaoService.listarTodas("campoInvalido", "desc");

        Sort esperado = Sort.by(Sort.Direction.DESC, "data");
        verify(transacaoRepository).findAll(esperado);
    }

    @Test
    void deveBuscarPorDescricaoComTrimEOrdenacao() {
        when(transacaoRepository.findByDescricaoContainingIgnoreCase(eq("mercado"), any(Sort.class)))
                .thenReturn(List.of());

        transacaoService.buscarPorDescricao("  mercado  ", "valor", "asc");

        Sort esperado = Sort.by(Sort.Direction.ASC, "valor");
        verify(transacaoRepository).findByDescricaoContainingIgnoreCase("mercado", esperado);
    }

    @Test
    void deveCalcularTotaisESaldoCorretamente() {
        Transacao receita = new Transacao();
        receita.setTipo(TipoTransacao.RECEITA);
        receita.setValor(new BigDecimal("3500.00"));

        Transacao despesa = new Transacao();
        despesa.setTipo(TipoTransacao.DESPESA);
        despesa.setValor(new BigDecimal("1200.50"));

        when(transacaoRepository.findAll()).thenReturn(List.of(receita, despesa));

        assertEquals(new BigDecimal("3500.00"), transacaoService.calcularTotalReceitas());
        assertEquals(new BigDecimal("1200.50"), transacaoService.calcularTotalDespesas());
        assertEquals(new BigDecimal("2299.50"), transacaoService.calcularSaldo());
    }

    @Test
    void deveResolverCategoriaEDefinirAtivoAoSalvar() {
        Categoria cat = new Categoria("Salário");
        cat.setId(1L);

        Transacao nova = new Transacao();
        nova.setDescricao("Salário");
        nova.setValor(new BigDecimal("3500.00"));
        nova.setData(LocalDate.of(2026, 11, 24));
        nova.setTipo(TipoTransacao.RECEITA);
        nova.setCategoria(cat);
        nova.setAtivo(false);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(transacaoRepository.save(any(Transacao.class))).thenAnswer(inv -> inv.getArgument(0));

        Transacao salva = transacaoService.salvar(nova);

        assertTrue(salva.getAtivo());
        assertEquals("Salário", salva.getCategoria().getNome());
    }

    @Test
    void deveLancarNotFoundQuandoCategoriaNaoExiste() {
        Categoria cat = new Categoria();
        cat.setId(999L);
        Transacao nova = new Transacao();
        nova.setCategoria(cat);

        when(categoriaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> transacaoService.salvar(nova));
    }
}
