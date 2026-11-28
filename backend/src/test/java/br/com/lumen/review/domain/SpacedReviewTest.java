package br.com.lumen.review.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.lumen.review.domain.SpacedReview.Item;

class SpacedReviewTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 23);

    @Test
    void erroNovoEntraNaRevisaoParaAmanha() {
        assertThat(SpacedReview.after(null, false, TODAY)).isEqualTo(new Item(0, TODAY.plusDays(1)));
    }

    @Test
    void acertoSemItemNaoCriaRevisao() {
        assertThat(SpacedReview.after(null, true, TODAY)).isNull();
    }

    @Test
    void acertosNoPrazoAvancam1_3_7DiasESaem() {
        Item i = new Item(0, TODAY);
        i = SpacedReview.after(i, true, TODAY);
        assertThat(i).isEqualTo(new Item(1, TODAY.plusDays(3)));
        i = SpacedReview.after(i, true, i.dueOn());
        assertThat(i).isEqualTo(new Item(2, TODAY.plusDays(3 + 7)));
        assertThat(SpacedReview.after(i, true, i.dueOn())).isNull();
    }

    @Test
    void acertarAntesDoPrazoNaoAdianta() {
        Item i = new Item(1, TODAY.plusDays(2));
        assertThat(SpacedReview.after(i, true, TODAY)).isSameAs(i);
    }

    @Test
    void acertarAtrasadoContaComoNoPrazo() {
        assertThat(SpacedReview.after(new Item(0, TODAY.minusDays(5)), true, TODAY)).isEqualTo(new Item(1, TODAY.plusDays(3)));
    }

    @Test
    void errarDeNovoVoltaAoComeco() {
        assertThat(SpacedReview.after(new Item(2, TODAY.plusDays(4)), false, TODAY)).isEqualTo(new Item(0, TODAY.plusDays(1)));
    }
}
