package br.ufpb.homebroker.carteira.dto;

import br.ufpb.homebroker.carteira.model.PosicaoAtivo;
import java.math.BigDecimal;
import java.util.List;

public record CarteiraResponse(
    Long contaId,
    String titular,
    BigDecimal saldo,
    List<PosicaoAtivo> ativos
) {}