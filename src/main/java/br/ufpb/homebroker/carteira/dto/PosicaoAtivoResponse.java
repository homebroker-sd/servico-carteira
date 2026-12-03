package br.ufpb.homebroker.carteira.dto;

import br.ufpb.homebroker.carteira.model.PosicaoAtivo;
import java.math.BigDecimal;

public record PosicaoAtivoResponse(
        Long id,
        String ticker,
        Integer quantidade,
        BigDecimal precoMedio
) {
    public static PosicaoAtivoResponse fromEntity(PosicaoAtivo posicao) {
        return new PosicaoAtivoResponse(
                posicao.getId(),
                posicao.getTicker(),
                posicao.getQuantidade(),
                posicao.getPrecoMedio()
        );
    }
}