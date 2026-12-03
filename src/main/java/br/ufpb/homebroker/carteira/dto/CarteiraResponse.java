package br.ufpb.homebroker.carteira.dto;

import java.math.BigDecimal;
import java.util.List;

public record CarteiraResponse(
        Long contaId,
        String titular,
        BigDecimal saldo,
        List<PosicaoAtivoResponse> ativos
) {}