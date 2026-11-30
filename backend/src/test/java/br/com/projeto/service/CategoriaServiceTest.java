package br.com.projeto.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.projeto.model.Categoria;
import br.com.projeto.repository.CategoriaRepository;
import br.com.projeto.repository.TransacaoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private TransacaoRepository transacaoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void deveRemoverEspacosAoSalvarCategoria() {
        Categoria entrada = new Categoria("  Investimentos  ");
        when(categoriaRepository.existsByNomeIgnoreCase("Investimentos")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        Categoria salva = categoriaService.salvar(entrada);

        assertEquals("Investimentos", salva.getNome());
    }

    @Test
    void deveLancarExcecaoAoSalvarCategoriaDuplicada() {
        when(categoriaRepository.existsByNomeIgnoreCase("Salário")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> categoriaService.salvar(new Categoria("Salário")));
    }

    @Test
    void deveBloquearExclusaoQuandoExisteTransacaoAtiva() {
        when(categoriaRepository.existsById(1L)).thenReturn(true);
        when(transacaoRepository.existsByCategoriaId(1L)).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> categoriaService.excluir(1L));

        assertEquals("Não é possível excluir uma categoria vinculada a transações.", ex.getMessage());
        verify(categoriaRepository, never()).deleteById(any());
    }

    @Test
    void deveBloquearExclusaoQuandoExisteApenasHistoricoSoftDeleted() {
        when(categoriaRepository.existsById(3L)).thenReturn(true);
        when(transacaoRepository.existsByCategoriaId(3L)).thenReturn(false);
        when(transacaoRepository.countTotalByCategoriaId(3L)).thenReturn(1L);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> categoriaService.excluir(3L));

        assertEquals("Não é possível excluir esta categoria pois ela possui transações no histórico de exclusões.",
                ex.getMessage());
        verify(categoriaRepository, never()).deleteById(any());
    }

    @Test
    void deveExcluirCategoriaSemVinculos() {
        when(categoriaRepository.existsById(5L)).thenReturn(true);
        when(transacaoRepository.existsByCategoriaId(5L)).thenReturn(false);
        when(transacaoRepository.countTotalByCategoriaId(5L)).thenReturn(0L);

        categoriaService.excluir(5L);

        verify(categoriaRepository).deleteById(5L);
    }

    @Test
    void deveLancarNotFoundAoExcluirCategoriaInexistente() {
        when(categoriaRepository.existsById(99L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class, () -> categoriaService.excluir(99L));
    }
}
